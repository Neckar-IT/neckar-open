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

import com.auth0.jwt.interfaces.Payload
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * The Keycloak client whose service account sent a token, read from [KeycloakClaim.AuthorizedParty].
 */
@Serializable
@JvmInline
value class ServiceAccountClientId(val value: String) {
  init {
    require(value.isNotBlank()) { "A service account client id is not blank" }
  }

  override fun toString(): String = value

  companion object {
    /** Keycloak names the user of the service account of client `<azp>` `service-account-<azp>`, in lower case. */
    const val ServiceAccountUsernamePrefix: String = "service-account-"
  }
}

/**
 * The client of the service account that sent the token of this call; `null` for the token of a person and for a call without token.
 */
fun ApplicationCall.findServiceAccountClientId(): ServiceAccountClientId? {
  return principal<JWTPrincipal>()?.payload?.findServiceAccountClientId()
}

/**
 * The client of the service account that sent this token; `null` for the token of a person.
 */
fun Payload.findServiceAccountClientId(): ServiceAccountClientId? {
  val authorizedParty = getClaimValueOrNull(KeycloakClaim.AuthorizedParty)?.takeIf { it.isNotBlank() } ?: return null
  val preferredUsername = getClaimValueOrNull(KeycloakClaim.PreferredUsername)
  return ServiceAccountClientId(authorizedParty).takeIf { preferredUsername == "${ServiceAccountClientId.ServiceAccountUsernamePrefix}${authorizedParty.lowercase()}" }
}
