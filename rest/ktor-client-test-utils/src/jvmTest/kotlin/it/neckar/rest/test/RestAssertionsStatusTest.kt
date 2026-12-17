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
package it.neckar.rest.test

import assertk.*
import assertk.assertions.*
import io.ktor.client.engine.mock.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import it.neckar.rest.ktor.client.test.createMockClient
import org.junit.jupiter.api.Test

class RestAssertionsStatusTest {

  private val assertionsByStatus: Map<HttpStatusCode, Assert<HttpResponse>.() -> Unit> = mapOf(
    HttpStatusCode.OK to { isOk() },
    HttpStatusCode.Created to { isCreated() },
    HttpStatusCode.Accepted to { isAccepted() },
    HttpStatusCode.NotModified to { isNotModified() },
    HttpStatusCode.BadRequest to { isBadRequest() },
    HttpStatusCode.Unauthorized to { isUnauthorized() },
    HttpStatusCode.Forbidden to { isForbidden() },
    HttpStatusCode.NotFound to { isNotFound() },
    HttpStatusCode.Conflict to { isConflict() },
    HttpStatusCode.PayloadTooLarge to { isPayloadTooLarge() },
    HttpStatusCode.InternalServerError to { isInternalServerError() },
    HttpStatusCode.ServiceUnavailable to { isServiceUnavailable() },
  )

  private suspend fun responseWith(status: HttpStatusCode): HttpResponse {
    return createMockClient(clientConfig = { expectSuccess = false }) {
      respond("", status)
    }.use { client -> client.get("does-not-matter-at-all") }
  }

  @Test
  suspend fun testEachAssertionAcceptsOnlyItsStatus() {
    val responses: Map<HttpStatusCode, HttpResponse> = assertionsByStatus.keys.associateWith { responseWith(it) }

    assertionsByStatus.forEach { (expected, assertion) ->
      assertThat(responses.getValue(expected)).assertion()

      responses.filterKeys { it != expected }.forEach { (other, response) ->
        assertFailure {
          assertThat(response).assertion()
        }.messageContains("expected:<$expected> but was:<$other>")
      }
    }
  }

  @Test
  suspend fun testTheFailureNamesTheSubject() {
    assertFailure {
      assertThat(responseWith(HttpStatusCode.InternalServerError), "status of the reset").isAccepted()
    }.messageContains("expected [status of the reset]:<${HttpStatusCode.Accepted}> but was:<${HttpStatusCode.InternalServerError}>")
  }

  @Test
  suspend fun testSuccessAccepts204AndNamesTheSubjectOfA404() {
    assertThat(responseWith(HttpStatusCode.NoContent)).isHttpStatusSuccess()

    assertFailure {
      assertThat(responseWith(HttpStatusCode.NotFound), "status of the lookup").isHttpStatusSuccess()
    }.messageContains("expected [status of the lookup] a success status but was:<${HttpStatusCode.NotFound}>")
  }
}
