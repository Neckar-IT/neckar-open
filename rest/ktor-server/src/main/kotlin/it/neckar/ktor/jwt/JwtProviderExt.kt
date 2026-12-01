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

import com.auth0.jwk.JwkProvider
import io.ktor.server.auth.AuthenticationConfig
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTAuthenticationProvider
import io.ktor.server.auth.jwt.JWTConfigureFunction
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.routing.Route
import it.neckar.rest.jwt.JwtIssuer

/**
 * Registers the `jwt` provider [name].
 */
fun AuthenticationConfig.jwt(name: AuthProviderName, configure: JWTAuthenticationProvider.Config.() -> Unit) {
  jwt(name.value, configure)
}

/**
 * Verifies the signature against [jwkProvider] and the `iss` claim against [issuer].
 */
fun JWTAuthenticationProvider.Config.verifier(jwkProvider: JwkProvider, issuer: JwtIssuer, configure: JWTConfigureFunction = {}) {
  verifier(jwkProvider, issuer.value, configure)
}

/**
 * Guards [build]: the caller authenticates with the first of [providers] that accepts its credential. Throws [IllegalArgumentException]
 * for no provider.
 */
fun Route.authenticate(providers: List<AuthProviderName>, build: Route.() -> Unit): Route {
  require(providers.isNotEmpty()) { "A guarded route needs at least one provider" }
  return authenticate(*providers.map { it.value }.toTypedArray(), build = build)
}
