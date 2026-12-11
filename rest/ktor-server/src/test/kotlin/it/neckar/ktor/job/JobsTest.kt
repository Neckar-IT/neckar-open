/*
 * Copyright (C) 2013-2026 Neckar IT GmbH, Mössingen, Germany
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Linking this library statically or dynamically with other modules is
 * making a combined work based on this library. Thus, the terms and
 * conditions of the GNU General Public License cover the whole combination.
 *
 * As a special exception, the copyright holders of this library give you
 * permission to link this library with independent modules, regardless of
 * the license terms of these independent modules, and to copy and distribute
 * the resulting combined work under terms of your choice, provided that every
 * copy of the combined work is accompanied by a complete copy of the source
 * code of this library.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package it.neckar.ktor.job

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import it.neckar.ktor.jwt.ServiceAccountClientId
import it.neckar.open.tenancy.Tenant
import it.neckar.open.time.NowClock
import it.neckar.rest.job.JobId
import it.neckar.user.User
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class JobsTest {

  private val owner: JobOwner = JobOwner.User(Tenant.Id.random(), User.Id.random())

  private fun anotherOwner(): JobOwner = JobOwner.User(Tenant.Id.random(), User.Id.random())

  private val createdAt: Instant = Instant.parse("2026-01-01T00:00:00Z")

  @Test
  fun `a job whose work outlasts its maxDuration ends as timed out`(): Unit = runTest {
    val jobs = jobs(failureOf = { "failed" })

    val job = (jobs.start(owner, 60.seconds, backgroundScope) { awaitCancellation() } as StartJobResult.Started).job
    advanceTimeBy(60.seconds - 1.milliseconds)
    runCurrent()
    assertThat(job.state.value).isEqualTo(JobState.Running)

    advanceTimeBy(1.milliseconds)
    runCurrent()
    assertThat(job.state.value).isEqualTo(JobState.TimedOut(60.seconds))
  }

  @Test
  fun `the time a job waits as queued counts against its maxDuration`(): Unit = runTest {
    val jobs = jobs(failureOf = { "failed" })
    val release = CompletableDeferred<Unit>()
    repeat(MaxConcurrentJobs) { jobs.start(anotherOwner(), 30.minutes, backgroundScope) { release.await(); JobState.Succeeded("done") } }

    val queued = (jobs.start(owner, 10.seconds, backgroundScope) { JobState.Succeeded("late") } as StartJobResult.Started).job
    advanceTimeBy(10.seconds - 1.milliseconds)
    runCurrent()
    assertThat(queued.state.value).isEqualTo(JobState.Queued)

    advanceTimeBy(1.milliseconds)
    runCurrent()
    assertThat(queued.state.value).isEqualTo(JobState.TimedOut(10.seconds))
  }

  @Test
  suspend fun `an Error of the job ends it as failed, so it frees the place of its owner`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed: ${it.message}" })
    val failing = (jobs.start(owner, MaxDuration, CoroutineScope(coroutineContext + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })) {
      throw NotImplementedError("render")
    } as StartJobResult.Started).job

    assertThat(failing.state.first { it is JobState.Finished }).isEqualTo(JobState.Failed("failed: Job ${failing.id} ended without a result"))
    val blockedScope = CoroutineScope(coroutineContext + SupervisorJob())
    val next = List(MaxUnfinishedJobsPerOwner) { jobs.start(owner, MaxDuration, blockedScope) { awaitCancellation() } }
    blockedScope.cancel()
    assertThat(next.all { it is StartJobResult.Started }).isTrue()
  }

  @Test
  fun `a maxDuration at the retention is refused, so every result stays readable`(): Unit = runTest {
    val jobs = jobs(failureOf = { "failed" })

    assertFailure { jobs.start(owner, Retention, backgroundScope) { JobState.Succeeded("done") } }.isInstanceOf(IllegalArgumentException::class)
  }

  @Test
  suspend fun `a service account finds its own job, and no other service account or user finds it`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed" })
    val tenderService = JobOwner.ServiceAccount(ServiceAccountClientId("tender-service"))
    val job = (jobs.start(tenderService, MaxDuration, this) { JobState.Succeeded("done") } as StartJobResult.Started).job

    assertThat(jobs.find(job.id, JobOwner.ServiceAccount(ServiceAccountClientId("tender-service")))).isNotNull()
    assertThat(jobs.find(job.id, JobOwner.ServiceAccount(ServiceAccountClientId("ideas-service")))).isNull()
    assertThat(jobs.find(job.id, owner)).isNull()
    assertThat(jobs.find(JobId.random(), tenderService)).isNull()
  }

  @Test
  suspend fun `the job beyond the limit of unfinished jobs is refused, and a finished job frees its place`(): Unit = coroutineScope {
    val release = CompletableDeferred<Unit>()
    val jobs = jobs(failureOf = { "failed" })

    val started = (1..MaxUnfinishedJobsPerOwner).map {
      jobs.start(owner, MaxDuration, this) { release.await(); JobState.Succeeded("done") }
    }
    assertThat(started.map { it::class }).isEqualTo(List(MaxUnfinishedJobsPerOwner) { StartJobResult.Started::class })
    assertThat(jobs.start(owner, MaxDuration, this) { JobState.Succeeded("done") }).isInstanceOf(StartJobResult.TooManyJobs::class)

    assertThat(jobs.start(anotherOwner(), MaxDuration, this) { JobState.Succeeded("done") }).isInstanceOf(StartJobResult.Started::class)

    release.complete(Unit)
    started.forEach { (it as StartJobResult.Started).job.state.first { state -> state is JobState.Finished } }
    assertThat(jobs.start(owner, MaxDuration, this) { JobState.Succeeded("done") }).isInstanceOf(StartJobResult.Started::class)
  }

  @Test
  suspend fun `a job waits as queued while the maximum of jobs runs`(): Unit = coroutineScope {
    val release = CompletableDeferred<Unit>()
    val jobs = jobs(failureOf = { "failed" })

    // One owner per job keeps the per-owner limit out of this test.
    val running = (1..MaxConcurrentJobs).map { (jobs.start(anotherOwner(), MaxDuration, this) { release.await(); JobState.Succeeded("done") } as StartJobResult.Started).job }
    running.forEach { job -> job.state.first { it == JobState.Running } }

    val queued = (jobs.start(anotherOwner(), MaxDuration, this) { JobState.Succeeded("done") } as StartJobResult.Started).job
    assertThat(withTimeoutOrNull(200.milliseconds) { queued.state.first { it != JobState.Queued } }).isNull()

    release.complete(Unit)
    assertThat(queued.state.first { it is JobState.Finished }).isEqualTo(JobState.Succeeded("done"))
  }

  @Test
  suspend fun `an exception of the job ends it as failed`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed: ${it.message}" })

    val job = (jobs.start(owner, MaxDuration, this) { throw IllegalStateException("renderer down") } as StartJobResult.Started).job

    assertThat(job.state.first { it is JobState.Finished }).isEqualTo(JobState.Failed("failed: renderer down"))
  }

  @Test
  suspend fun `a timeout inside the job ends it as failed`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed: ${it::class.simpleName}" })

    val job = (jobs.start(owner, MaxDuration, this) { withTimeout(1.milliseconds) { awaitCancellation() } } as StartJobResult.Started).job

    assertThat(job.state.first { it is JobState.Finished }).isEqualTo(JobState.Failed("failed: TimeoutCancellationException"))
  }

  @Test
  suspend fun `a finished job is kept until its retention ends, then handed over and removed`(): Unit = coroutineScope {
    val removed = mutableListOf<JobId>()
    val jobs = jobs(failureOf = { "failed" }, onRemoved = { removed.add(it.id) }, clock = fixedClock(createdAt))
    val job = (jobs.start(owner, MaxDuration, this) { JobState.Succeeded("done") } as StartJobResult.Started).job
    job.state.first { it is JobState.Finished }
    assertThat(job.createdAt).isEqualTo(createdAt)

    jobs.removeExpired(createdAt + Retention - 1.milliseconds)
    assertThat(jobs.find(job.id, owner)).isNotNull()

    jobs.removeExpired(createdAt + Retention)
    assertThat(jobs.find(job.id, owner)).isNull()
    assertThat(removed).containsExactly(job.id)
  }

  @Test
  fun `the retention sweep removes a finished job once its clock has passed the retention`(): Unit = runTest {
    var clockTime = createdAt
    val removed = mutableListOf<JobId>()
    val jobs = jobs(
      failureOf = { "failed" },
      onRemoved = { removed.add(it.id) },
      clock = object : Clock {
        override fun now(): Instant = clockTime
      },
    )
    val job = (jobs.start(owner, MaxDuration, backgroundScope) { JobState.Succeeded("done") } as StartJobResult.Started).job
    jobs.launchRetentionSweep(backgroundScope)

    advanceTimeBy(Jobs.SweepInterval)
    runCurrent()
    assertThat(job.state.value).isEqualTo(JobState.Succeeded("done"))
    assertThat(jobs.find(job.id, owner)).isNotNull()

    clockTime = createdAt + Retention
    advanceTimeBy(Jobs.SweepInterval)
    runCurrent()
    assertThat(removed).containsExactly(job.id)
  }

  @Test
  suspend fun `a job whose removal fails stays for the next sweep, and the other expired jobs are removed`(): Unit = coroutineScope {
    val removed = mutableListOf<JobId>()
    var failNext = true
    val jobs = jobs(
      failureOf = { "failed" },
      onRemoved = { job ->
        if (failNext) {
          failNext = false
          throw IllegalStateException("object storage down")
        }
        removed.add(job.id)
      },
      clock = fixedClock(createdAt),
    )
    val finished = (1..2).map { (jobs.start(owner, MaxDuration, this) { JobState.Succeeded("done") } as StartJobResult.Started).job }
    finished.forEach { job -> job.state.first { it is JobState.Finished } }
    val expiry = createdAt + Retention

    // The map decides which job is handed over first, so `removed` tells which one failed.
    jobs.removeExpired(expiry)
    assertThat(removed).hasSize(1)
    val failed = finished.single { it.id !in removed }
    assertThat(jobs.find(failed.id, owner)).isNotNull()

    jobs.removeExpired(expiry)
    assertThat(jobs.find(failed.id, owner)).isNull()
  }

  @Test
  suspend fun `a cancelled scope ends its job as failed`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed: ${it.message}" })
    val serviceScope = CoroutineScope(coroutineContext + kotlinx.coroutines.Job())
    val job = (jobs.start(owner, MaxDuration, serviceScope) { awaitCancellation() } as StartJobResult.Started).job
    job.state.first { it == JobState.Running }

    serviceScope.coroutineContext.job.cancelAndJoin()

    assertThat(job.state.value).isEqualTo(JobState.Failed("failed: Job ${job.id} ended without a result"))
  }

  @Test
  suspend fun `a scope cancelled before the job runs ends it as failed`(): Unit = coroutineScope {
    val jobs = jobs(failureOf = { "failed: ${it.message}" })
    val cancelledScope = CoroutineScope(coroutineContext + SupervisorJob()).apply { cancel() }

    val job = (jobs.start(owner, MaxDuration, cancelledScope) { JobState.Succeeded("done") } as StartJobResult.Started).job

    assertThat(job.state.first { it is JobState.Finished }).isEqualTo(JobState.Failed("failed: Job ${job.id} ended without a result"))
  }

  @Test
  suspend fun `a running job is kept past the retention`(): Unit = coroutineScope {
    val release = CompletableDeferred<Unit>()
    val jobs = jobs(failureOf = { "failed" })
    val job = (jobs.start(owner, MaxDuration, this) { release.await(); JobState.Succeeded("done") } as StartJobResult.Started).job
    job.state.first { it == JobState.Running }

    jobs.removeExpired(job.createdAt + Retention)

    assertThat(jobs.find(job.id, owner)).isNotNull()
    release.complete(Unit)
  }

  private fun jobs(
    failureOf: (Exception) -> String,
    onRemoved: suspend (Job<String, String>) -> Unit = {},
    clock: Clock = NowClock,
  ): Jobs<String, String> = Jobs(
    failureOf = failureOf,
    maxConcurrentJobs = MaxConcurrentJobs,
    maxUnfinishedJobsPerOwner = MaxUnfinishedJobsPerOwner,
    retention = Retention,
    onRemoved = onRemoved,
    clock = clock,
  )

  private fun fixedClock(at: Instant): Clock = object : Clock {
    override fun now(): Instant = at
  }

  private companion object {
    /** Differs from every other limit of this test, so a mix-up of two limits fails it. */
    const val MaxConcurrentJobs: Int = 2

    const val MaxUnfinishedJobsPerOwner: Int = 3

    val Retention: Duration = 1.hours

    val MaxDuration: Duration = 1.minutes
  }
}
