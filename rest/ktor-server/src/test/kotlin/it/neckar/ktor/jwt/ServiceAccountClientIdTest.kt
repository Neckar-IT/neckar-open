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
package it.neckar.ktor.jwt

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.Payload
import org.junit.jupiter.api.Test

class ServiceAccountClientIdTest {
  @Test
  fun `the token of a service account names its client`() {
    assertThat(payload(azp = "tender-service", preferredUsername = "service-account-tender-service").findServiceAccountClientId())
      .isEqualTo(ServiceAccountClientId("tender-service"))
  }

  @Test
  fun `the token of a person who signed in at a client names no service account`() {
    assertThat(payload(azp = "tender-service", preferredUsername = "johannes").findServiceAccountClientId()).isNull()
  }

  @Test
  fun `a token without azp names no service account`() {
    assertThat(payload(azp = null, preferredUsername = "service-account-tender-service").findServiceAccountClientId()).isNull()
  }

  @Test
  fun `a client id in upper case matches the user name Keycloak writes in lower case`() {
    assertThat(payload(azp = "Tender-Service", preferredUsername = "service-account-tender-service").findServiceAccountClientId())
      .isEqualTo(ServiceAccountClientId("Tender-Service"))
  }

  @Test
  fun `a blank azp and a token without user name name no service account`() {
    assertThat(payload(azp = " ", preferredUsername = "service-account- ").findServiceAccountClientId()).isNull()
    assertThat(payload(azp = "tender-service", preferredUsername = null).findServiceAccountClientId()).isNull()
  }

  private fun payload(azp: String?, preferredUsername: String?): Payload {
    val token = JWT.create()
      .apply { preferredUsername?.let { withClaim(KeycloakClaim.PreferredUsername, it) } }
      .apply { azp?.let { withClaim(KeycloakClaim.AuthorizedParty, it) } }
      .sign(Algorithm.none())
    return JWT.decode(token)
  }
}
