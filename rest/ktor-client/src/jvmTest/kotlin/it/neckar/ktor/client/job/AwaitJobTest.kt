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
package it.neckar.ktor.client.job

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import it.neckar.ktor.client.createHttpClient
import it.neckar.open.http.Url
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.net.ConnectException
import kotlin.time.Duration.Companion.seconds

class AwaitJobTest {
  private val statusUrl: Url.Absolute = Url.Absolute("https://service.example/api/jobs/5f1e0000-0000-0000-0000-000000000001")

  @Test
  fun `a job that answers pending twice and then succeeded is succeeded, polled every pollInterval`() = runTest {
    val pollTimes = mutableListOf<Long>()
    val client = createHttpClient(mockEngine {
      pollTimes.add(testScheduler.currentTime)
      respond(if (pollTimes.size <= 2) "pending" else "succeeded:report.pdf")
    }, "await-job-test", requestTimeout = 5.seconds)

    assertThat(client.awaitJob(statusUrl, pollInterval = 2.seconds, maxDuration = 60.seconds, readState = ::readState)).isEqualTo(AwaitedJob.Succeeded("report.pdf"))
    assertThat(pollTimes).containsExactly(0L, 2_000L, 4_000L)
  }

  @Test
  fun `every poll carries the configured request`() = runTest {
    val authorizations = mutableListOf<String?>()
    var polls = 0
    val client = createHttpClient(mockEngine { request ->
      authorizations.add(request.headers[HttpHeaders.Authorization])
      polls++
      respond(if (polls <= 1) "pending" else "succeeded:report.pdf")
    }, "await-job-test", requestTimeout = 5.seconds)

    val _ = client.awaitJob(statusUrl, maxDuration = 60.seconds, configureRequest = { header(HttpHeaders.Authorization, "Bearer abc") }, readState = ::readState)

    assertThat(authorizations).containsExactly("Bearer abc", "Bearer abc")
  }

  @Test
  fun `a failed job is failed`() = runTest {
    val client = createHttpClient(mockEngine { respond("failed:renderer down") }, "await-job-test", requestTimeout = 5.seconds)

    assertThat(client.awaitJob(statusUrl, maxDuration = 60.seconds, readState = ::readState)).isEqualTo(AwaitedJob.Failed("renderer down"))
  }

  @Test
  fun `a status that answers not found is lost`() = runTest {
    val client = createHttpClient(mockEngine { respond("", HttpStatusCode.NotFound) }, "await-job-test", requestTimeout = 5.seconds)

    assertThat(client.awaitJob(statusUrl, maxDuration = 60.seconds, readState = ::readState)).isEqualTo(AwaitedJob.Lost)
  }

  @Test
  fun `a status that answers later than the requestTimeout is unanswered`() = runTest {
    val client = createHttpClient(mockEngine {
      delay(6.seconds)
      respond("pending")
    }, "await-job-test", requestTimeout = 5.seconds)

    val awaited = client.awaitJob(statusUrl, maxDuration = 60.seconds, readState = ::readState)

    assertThat(awaited).isInstanceOf(AwaitedJob.Unanswered::class)
    assertThat((awaited as AwaitedJob.Unanswered).cause).isInstanceOf(HttpRequestTimeoutException::class)
  }

  @Test
  fun `a status whose connection is refused is unanswered`() = runTest {
    val client = createHttpClient(mockEngine { throw ConnectException("Connection refused") }, "await-job-test", requestTimeout = 5.seconds)

    val awaited = client.awaitJob(statusUrl, maxDuration = 60.seconds, readState = ::readState)

    assertThat(awaited).isInstanceOf(AwaitedJob.Unanswered::class)
    assertThat((awaited as AwaitedJob.Unanswered).cause).isInstanceOf(ConnectException::class)
  }

  @Test
  fun `a job that stays pending beyond maxDuration is timed out`() = runTest {
    val client = createHttpClient(mockEngine { respond("pending") }, "await-job-test", requestTimeout = 5.seconds)

    assertThat(client.awaitJob(statusUrl, maxDuration = 60.seconds, readState = ::readState)).isEqualTo(AwaitedJob.TimedOut(60.seconds))
  }

  /** Runs the engine on the virtual time of the test, so [awaitJob] and the engine share one clock. */
  private fun TestScope.mockEngine(handler: MockRequestHandler): HttpClientEngine = MockEngine.create {
    dispatcher = StandardTestDispatcher(testScheduler)
    addHandler(handler)
  }

  private suspend fun readState(response: HttpResponse): JobStateView<String> {
    if (response.status == HttpStatusCode.NotFound) {
      return JobStateView.NotFound
    }
    val body = response.bodyAsText()
    return when {
      body == "pending" -> JobStateView.Pending
      body.startsWith("succeeded:") -> JobStateView.Succeeded(body.removePrefix("succeeded:"))
      else -> JobStateView.Failed(body.removePrefix("failed:"))
    }
  }
}
