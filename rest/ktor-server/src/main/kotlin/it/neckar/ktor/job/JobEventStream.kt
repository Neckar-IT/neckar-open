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

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.header
import io.ktor.server.response.respondTextWriter
import it.neckar.open.kotlin.serializers.JsonFormat
import kotlinx.coroutines.flow.transformWhile
import kotlinx.serialization.KSerializer
import java.io.Writer

/**
 * Answers the state of [job] as server-sent events, one [Response] per event: the current state, then each later state the
 * stream sees, ending after the first [JobState.Finished]. A `null` [job] answers [notFound] as the only event.
 */
suspend fun <Success, Failure, Response> ApplicationCall.respondJobEvents(
  job: Job<Success, Failure>?,
  serializer: KSerializer<Response>,
  notFound: Response,
  responseOf: suspend (Job<Success, Failure>, JobState<Success, Failure>) -> Response,
) {
  response.header(HttpHeaders.CacheControl, "no-cache, no-store")
  // A proxy that buffers the response would hold back every event until the job ends.
  response.header("X-Accel-Buffering", "no")
  respondTextWriter(contentType = ContentType.Text.EventStream) {
    if (job == null) {
      writeEvent(serializer, notFound)
      return@respondTextWriter
    }
    job.state
      .transformWhile { state ->
        emit(state)
        state !is JobState.Finished
      }
      .collect { state -> writeEvent(serializer, responseOf(job, state)) }
  }
}

/** `JsonFormat.Wire` writes one line, the single `data:` field of the event. */
private fun <Response> Writer.writeEvent(serializer: KSerializer<Response>, response: Response) {
  write("data: ${JsonFormat.Wire.encodeToString(serializer, response)}\n\n")
  flush()
}
