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
package it.neckar.rest.test.ktor

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.sun.net.httpserver.HttpServer
import io.opentelemetry.api.GlobalOpenTelemetry
import it.neckar.ktor.jwt.jwks.JwksTestKey
import it.neckar.ktor.jwt.jwks.jwksJsonOf
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.time.monotonicTimeSource
import it.neckar.projects.common.Port
import it.neckar.rest.jwt.JwtCookies
import it.neckar.rest.jwt.JwtToken
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/**
 * What a smoke test passes to the start command of the service: the HTTP port and the Keycloak realm URL.
 */
class SmokeTestService(
  /** A free port on the loopback address; the start command serves HTTP on it. */
  val port: Port,
  /** The realm URL of a local Keycloak stand-in that publishes the JWKS of the signing key of the smoke test. */
  val keycloakRealmUrl: String,
)

/** Status and body of one response. */
data class SmokeTestResponse(val status: Int, val body: String) {
  /** The keys of `paths` of the OpenAPI document in [body]. */
  fun openApiPaths(): Set<String> = JsonFormat.Wire.parseToJsonElement(body).jsonObject["paths"]?.jsonObject?.keys.orEmpty()
}

/** The four responses a smoke test asserts. */
data class SmokeTestResponses(
  /** `GET /<apiPrefix>/health/live` */
  val live: SmokeTestResponse,
  /** `GET /<apiPrefix>/health/ready`, the first `200` within the budget or the last answer */
  val ready: SmokeTestResponse,
  /** `GET /<apiPrefix>/version` with an access token */
  val version: SmokeTestResponse,
  /** `GET /<apiPrefix>/doc/openapi` with an access token */
  val openApi: SmokeTestResponse,
)

/**
 * Starts a service through [start] on a background thread, waits up to [budget] until `GET /<apiPrefix>/health/ready` answers `200`,
 * reads health, version and OpenAPI document and stops the service.
 *
 * [start] runs the production start command of the service with [SmokeTestService.port] and [SmokeTestService.keycloakRealmUrl]; it blocks
 * until the server stops. The realm URL points at a local server that publishes the JWKS of a key pair of this smoke test; the access token of
 * `version` and `doc/openapi` is signed with that key pair and names [keycloakClientId] as audience, as a Keycloak token of the service does.
 * The service stops by an interrupt of the thread of [start]: the start command stops its server when its blocking wait is interrupted.
 * Fails when the port still accepts connections after the stop.
 *
 * Fails with the cause when [start] ends before the service is ready.
 */
fun startServiceForSmokeTest(
  apiPrefix: String,
  keycloakClientId: String,
  budget: Duration = 90.seconds,
  start: suspend (SmokeTestService) -> Unit,
): SmokeTestResponses {
  return startServiceForSmokeTest(apiPrefix, budget, start) { service, signingKey ->
    "Authorization" to "Bearer ${accessToken(signingKey, issuer = service.keycloakRealmUrl, audience = keycloakClientId)}"
  }
}

/**
 * Starts a service that signs its own access tokens and reads them from the access-token cookie, as [startServiceForSmokeTest] with a
 * Keycloak client id does; `version` and `doc/openapi` send [accessToken] in that cookie. The smoke test signs [accessToken] with the
 * signing secret it passes to the start command.
 */
fun startServiceForSmokeTest(
  apiPrefix: String,
  accessToken: JwtToken,
  budget: Duration = 90.seconds,
  start: suspend (SmokeTestService) -> Unit,
): SmokeTestResponses {
  return startServiceForSmokeTest(apiPrefix, budget, start) { _, _ -> "Cookie" to "${JwtCookies.accessToken.value}=${accessToken.token}" }
}

/**
 * Starts a service that serves `version` and `doc/openapi` without authentication, as [startServiceForSmokeTest] with a Keycloak client id
 * does; every request goes out without a credential. [SmokeTestService.keycloakRealmUrl] stays unused.
 */
fun startServiceForSmokeTest(
  apiPrefix: String,
  budget: Duration = 90.seconds,
  start: suspend (SmokeTestService) -> Unit,
): SmokeTestResponses {
  return startServiceForSmokeTest(apiPrefix, budget, start) { _, _ -> null }
}

private fun startServiceForSmokeTest(
  apiPrefix: String,
  budget: Duration,
  start: suspend (SmokeTestService) -> Unit,
  /** The name and value of the header that authenticates `version` and `doc/openapi`, null for a service without authentication */
  authentication: (SmokeTestService, JwksTestKey) -> Pair<String, String>?,
): SmokeTestResponses {
  val signingKey = JwksTestKey.named("smoke-test")
  val keycloak = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
  val realmPath = "/realms/smoke-test"
  keycloak.createContext("$realmPath/protocol/openid-connect/certs") { exchange ->
    val jwks = jwksJsonOf(signingKey).encodeToByteArray()
    exchange.responseHeaders.add("Content-Type", "application/json")
    exchange.sendResponseHeaders(200, jwks.size.toLong())
    exchange.responseBody.use { it.write(jwks) }
  }
  keycloak.start()

  val service = SmokeTestService(port = freePort(), keycloakRealmUrl = "http://127.0.0.1:${keycloak.address.port}$realmPath")
  //The start command registers the global OpenTelemetry once per JVM; another start in the same test JVM has registered it already
  GlobalOpenTelemetry.resetForTest()
  val startFailure = AtomicReference<Throwable?>(null)
  val serviceThread = Thread({
    try {
      runBlocking { start(service) }
    } catch (_: InterruptedException) {
      //The stop of the service
    } catch (e: Throwable) {
      startFailure.set(e)
    }
  }, "smoke-test-service")
  serviceThread.isDaemon = true
  serviceThread.start()

  try {
    val baseUrl = "http://127.0.0.1:${service.port.value}/$apiPrefix"
    val deadline = monotonicTimeSource.markNow() + budget
    var ready: SmokeTestResponse? = null
    while (ready?.status != 200 && deadline.hasNotPassedNow()) {
      if (serviceThread.isAlive.not()) {
        throw IllegalStateException("The service ended before it was ready", startFailure.get())
      }
      ready = getOrNull("$baseUrl/health/ready", PollRequestTimeout)
      if (ready?.status != 200) {
        Thread.sleep(PollInterval.inWholeMilliseconds)
      }
    }

    val authenticationHeader = authentication(service, signingKey)
    //A ready service may still build a large OpenAPI document on its first request: each request waits for the rest of the budget
    fun get(path: String, authenticated: Boolean = false): SmokeTestResponse =
      getOrNull("$baseUrl/$path", -deadline.elapsedNow(), authenticationHeader?.takeIf { authenticated })
        ?: error("The service did not answer [GET /$apiPrefix/$path] on port [${service.port}] within $budget")

    return SmokeTestResponses(
      live = get("health/live"),
      ready = ready ?: get("health/ready"),
      version = get("version", authenticated = true),
      openApi = get("doc/openapi", authenticated = true),
    )
  } finally {
    serviceThread.interrupt()
    serviceThread.join(StopTimeout.inWholeMilliseconds)
    keycloak.stop(0)
    check(serviceThread.isAlive.not()) { "The service did not stop within $StopTimeout" }
    check(acceptsConnections(service.port).not()) { "The service still listens on port [${service.port}] after its stop" }
  }
}

/**
 * A free TCP port on the loopback address.
 */
fun freePort(): Port = ServerSocket(0).use { Port(it.localPort) }

/** True while a server accepts connections on [port] of the loopback address. */
private fun acceptsConnections(port: Port): Boolean = try {
  Socket("127.0.0.1", port.value).close()
  true
} catch (_: ConnectException) {
  false
}

/** An access token in the form Keycloak issues it for a user of the client [audience], signed with [signingKey]. */
private fun accessToken(signingKey: JwksTestKey, issuer: String, audience: String): String {
  val now = Instant.now()
  return JWT.create()
    .withKeyId(signingKey.keyId.value)
    .withIssuer(issuer)
    .withAudience(audience)
    .withSubject("00000000-0000-0000-0000-000000000001")
    .withClaim("preferred_username", "smoke-test")
    .withClaim("email", "smoke-test@example.com")
    .withClaim("given_name", "Smoke")
    .withClaim("family_name", "Test")
    .withIssuedAt(now)
    .withExpiresAt(now.plus(1, ChronoUnit.HOURS))
    .sign(Algorithm.RSA256(signingKey.publicKey, signingKey.privateKey))
}

/** The response of `GET` [url], or null while nothing listens or no answer arrives within [timeout]. */
private fun getOrNull(url: String, timeout: Duration, authenticationHeader: Pair<String, String>? = null): SmokeTestResponse? {
  if (timeout <= Duration.ZERO) {
    return null
  }
  val request = HttpRequest.newBuilder(URI(url)).timeout(timeout.toJavaDuration()).GET()
    .apply { authenticationHeader?.let { (name, value) -> header(name, value) } }
    .build()
  return try {
    httpClient.send(request, HttpResponse.BodyHandlers.ofString()).let { SmokeTestResponse(it.statusCode(), it.body()) }
  } catch (_: ConnectException) {
    null
  } catch (_: HttpTimeoutException) {
    null
  }
}

private val httpClient: HttpClient = HttpClient.newHttpClient()

private val PollInterval: Duration = 200.milliseconds

/** The timeout of one readiness poll */
private val PollRequestTimeout: Duration = 5.seconds

/** Above the 5 s the start command gives its server to stop. */
private val StopTimeout: Duration = 10.seconds
