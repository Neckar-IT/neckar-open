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

import com.auth0.jwt.JWT
import com.auth0.jwt.exceptions.JWTDecodeException
import com.auth0.jwt.interfaces.DecodedJWT
import io.ktor.http.HttpStatusCode
import io.ktor.http.auth.HttpAuthHeader
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTAuthenticationProvider
import io.ktor.server.auth.jwt.JWTConfigureFunction
import io.ktor.server.auth.parseAuthorizationHeader
import io.ktor.server.response.respondText
import it.neckar.ktor.jwt.jwks.ActiveJwksJwkProvider
import it.neckar.ktor.jwt.jwks.JwkKeyId
import it.neckar.ktor.jwt.jwks.JwksKeyManager
import it.neckar.logging.Logger
import it.neckar.logging.LoggerFactory
import it.neckar.logging.debug
import it.neckar.rest.jwt.JwtIssuer

private val logger: Logger = LoggerFactory.getLogger("it.neckar.ktor.jwt.JwksTokenVerification")

/**
 * Signature, issuer and challenge of a token [issuer] signs with a key of [jwksKeyManager]; [configure] adds claims to verify, and
 * `validate` decides on the rest. A token naming a key the active set lacks may plan an out-of-turn fetch of the keys, when the prefilter of
 * [jwksKeyManager] finds the token plausible and its planner allows another fetch.
 */
fun JWTAuthenticationProvider.Config.verifyJwksSignedToken(issuer: JwtIssuer, jwksKeyManager: JwksKeyManager, configure: JWTConfigureFunction = {}) {
  // The one place an incoming token is visible before verification. Reading it here keeps the
  // unknown-kid decision out of the verifier, which only ever sees the active set.
  authHeader { call -> call.authorizationHeaderPlanningRefresh(jwksKeyManager) }

  verifier(ActiveJwksJwkProvider(jwksKeyManager), issuer, configure)

  // DEBUG, not WARN: this fires for every request that fails to authenticate, header or not. The
  // lambda form matters as much — a `{}` placeholder defers the formatting, not the argument.
  challenge { _, _ ->
    logger.debug { "JWT authentication challenge triggered; validating against ${jwksKeyManager.describeActiveSet()}" }
    @Suppress("Status4xxIsAProtocolError")
    call.respondText("", status = HttpStatusCode.Unauthorized)
  }
}

/**
 * The `Authorization` header of this call, and — as a side effect — an out-of-turn JWKS refresh
 * planned when the token names a `kid` the active set does not know, the prefilter finds the token
 * plausible and the planner allows another fetch.
 *
 * The request never waits for that refresh and is rejected either way; the next request after a
 * successful one goes through. Returns the header unchanged, so what the verifier sees is what the
 * caller sent.
 */
private fun ApplicationCall.authorizationHeaderPlanningRefresh(jwksKeyManager: JwksKeyManager): HttpAuthHeader? {
  // A malformed header throws BadRequestException, which Ktor answers with 400 as for every provider.
  val header = request.parseAuthorizationHeader() ?: return null

  val bearer = (header as? HttpAuthHeader.Single)?.takeIf { it.authScheme.equals(BearerScheme, ignoreCase = true) }
    ?: return header

  val token: DecodedJWT = try {
    JWT.decode(bearer.blob)
  } catch (e: JWTDecodeException) {
    // Only the type: the message of auth0 quotes the decoded text the caller sent.
    logger.debug { "Authorization header carries no decodable JWT (${e.javaClass.simpleName})" }
    return header
  }

  val keyId = token.keyId?.takeIf { it.isNotBlank() }?.let { JwkKeyId(it) } ?: return header
  if (jwksKeyManager.keyOf(keyId) != null) {
    return header
  }

  // WARN only for the planned refresh, which the planner bounds; the rejection stays DEBUG, because
  // a flood of distinct kids would otherwise write one line per request.
  if (jwksKeyManager.requestRefreshFor(keyId, token)) {
    logger.warn("Token names the unknown signing key '${keyId.loggable}' of ${jwksKeyManager.realmName} — rejecting it and refreshing the JWKS out of turn")
  } else {
    logger.debug("Rejecting a token that names the unknown signing key '${keyId.loggable}' of ${jwksKeyManager.realmName}; no refresh planned")
  }
  return header
}

private const val BearerScheme: String = "Bearer"

