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

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import it.neckar.ktor.client.get
import it.neckar.open.http.Url
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The poll interval of a caller that names none: a finished job is seen at most one second late, at one status request per second. */
val DefaultPollInterval: Duration = 1.seconds

/**
 * Polls the status of a job at [statusUrl] every [pollInterval] until [readState] reads a finished state, for at most [maxDuration] (ADL 0216).
 * Every status request runs with the `requestTimeout` of this client and [configureRequest]; [readState] also receives a status other than 2xx.
 */
suspend fun <V> HttpClient.awaitJob(
  statusUrl: Url.Absolute,
  pollInterval: Duration = DefaultPollInterval,
  maxDuration: Duration,
  configureRequest: HttpRequestBuilder.() -> Unit = {},
  readState: suspend (HttpResponse) -> JobStateView<V>,
): AwaitedJob<V> {
  return withTimeoutOrNull(maxDuration) {
    var awaited: AwaitedJob<V>? = null
    while (awaited == null) {
      awaited = try {
        when (val state = readState(get(statusUrl) {
          configureRequest()
          expectSuccess = false
        })) {
          JobStateView.Pending -> {
            delay(pollInterval)
            null
          }
          is JobStateView.Succeeded -> AwaitedJob.Succeeded(state.view)
          is JobStateView.Failed -> AwaitedJob.Failed(state.view)
          JobStateView.NotFound -> AwaitedJob.Lost
        }
      } catch (e: IOException) {
        // A timeout of the client is an IOException as well as a refused connection.
        AwaitedJob.Unanswered(e)
      }
    }
    awaited
  } ?: AwaitedJob.TimedOut(maxDuration)
}
