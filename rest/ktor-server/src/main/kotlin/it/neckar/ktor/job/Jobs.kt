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

import it.neckar.logging.Logger
import it.neckar.logging.LoggerFactory
import it.neckar.logging.getLogger
import it.neckar.open.time.NowClock
import it.neckar.rest.job.JobId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The jobs of every caller of one service instance, held in memory (ADL 0216): a restart loses them.
 * At most [maxConcurrentJobs] run at once, others wait as [JobState.Queued]; an owner has at most [maxUnfinishedJobsPerOwner] unfinished.
 */
class Jobs<Success, Failure>(
  /** Maps an [Exception] a job throws to its failure. */
  private val failureOf: (Exception) -> Failure,
  val maxConcurrentJobs: Int,
  val maxUnfinishedJobsPerOwner: Int,
  /** How long a job stays readable, counted from its creation; longer than every maxDuration, so a finished job stays readable. */
  val retention: Duration,
  /** Releases what a finished job holds beyond its state, such as its file in object storage, when [removeExpired] drops it. */
  private val onRemoved: suspend (Job<Success, Failure>) -> Unit = {},
  /** Dates every job [start] creates and every sweep of [launchRetentionSweep]. */
  private val clock: Clock = NowClock,
) {
  private val jobs: ConcurrentHashMap<JobId, Job<Success, Failure>> = ConcurrentHashMap()

  private val runSlots: Semaphore = Semaphore(maxConcurrentJobs)

  /** Guards the count of unfinished jobs against two starts of one owner at once. */
  private val startLock: Any = Any()

  /**
   * Creates a job of [owner] and runs [work] for it in [scope]; [work] returns the state the job ends in.
   * A job unfinished [maxDuration] after its start, queued time included, is cancelled and ends as [JobState.TimedOut].
   */
  fun start(
    owner: JobOwner,
    maxDuration: Duration,
    scope: CoroutineScope,
    work: suspend (JobId) -> JobState.Finished<Success, Failure>,
  ): StartJobResult<Success, Failure> {
    require(maxDuration < retention) { "The maxDuration $maxDuration of a job is shorter than the retention $retention, so its result stays readable" }
    val job: Job<Success, Failure> = synchronized(startLock) {
      if (countUnfinished(owner) >= maxUnfinishedJobsPerOwner) {
        return StartJobResult.TooManyJobs
      }
      Job<Success, Failure>(JobId.random(), owner, maxDuration, clock.now()).also { jobs[it.id] = it }
    }

    val launched = scope.launch {
      job.mutableState.value = try {
        // The wait for a run slot counts against maxDuration, so the caller waits maxDuration after the start at most.
        // Only the own timeout answers null; a timeout inside the work throws and fails the job like any other exception.
        withTimeoutOrNull(maxDuration) {
          runSlots.withPermit {
            job.mutableState.value = JobState.Running
            work(job.id)
          }
        } ?: JobState.TimedOut(maxDuration)
      } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        JobState.Failed(failureOf(e))
      }
    }
    // An Error, a failureOf that throws for the exception of the work and a scope cancelled before or during the run end the job as failed.
    launched.invokeOnCompletion { cause ->
      if (job.state.value !is JobState.Finished) {
        job.mutableState.value = JobState.Failed(failureOf(IllegalStateException("Job ${job.id} ended without a result", cause)))
      }
    }
    return StartJobResult.Started(job)
  }

  /**
   * The job [id] of [owner]; `null` for an unknown job and for the job of another owner, which look the same to the caller (ADL 0208).
   */
  fun find(id: JobId, owner: JobOwner): Job<Success, Failure>? {
    return jobs[id]?.takeIf { it.owner == owner }
  }

  /**
   * Hands every finished job created [retention] or longer before [now] to [onRemoved] and drops it.
   * A job whose [onRemoved] throws is logged and stays, so the next call hands it over again.
   */
  suspend fun removeExpired(now: Instant) {
    jobs.values
      .filter { it.isExpired(now) }
      .forEach { job ->
        try {
          onRemoved(job)
          jobs.remove(job.id)
        } catch (e: Exception) {
          currentCoroutineContext().ensureActive()
          logger.error("Removing expired job ${job.id} failed", e)
        }
      }
  }

  fun launchRetentionSweep(scope: CoroutineScope) {
    scope.launch {
      while (true) {
        delay(SweepInterval)
        removeExpired(clock.now())
      }
    }
  }

  private fun Job<Success, Failure>.isExpired(now: Instant): Boolean {
    return state.value is JobState.Finished && createdAt + retention <= now
  }

  private fun countUnfinished(owner: JobOwner): Int {
    return jobs.values.count { it.owner == owner && it.state.value !is JobState.Finished }
  }

  companion object {
    private val logger: Logger = LoggerFactory.getLogger<Jobs<*, *>>()

    val SweepInterval: Duration = 5.minutes
  }
}
