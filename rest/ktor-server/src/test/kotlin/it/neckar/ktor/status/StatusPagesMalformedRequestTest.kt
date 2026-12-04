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
package it.neckar.ktor.status

import assertk.assertThat
import assertk.assertions.isEqualTo
import io.ktor.server.application.Application
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.request.contentType
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.mockk.mockk
import it.neckar.ktor.installJson
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.test.utils.DisableLogging
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.Socket

/**
 * Malformed headers and percent-encoding sent over the wire against Netty, which [installStatusPages] answers with 400. The test client
 * of `testApplication` refuses an unparseable Content-Type before sending it.
 */
@DisableLogging
class StatusPagesMalformedRequestTest {
  private lateinit var server: EmbeddedServer<*, *>
  private var port: Int = 0

  @BeforeEach
  fun startServer() {
    server = embeddedServer(Netty, port = 0) { malformedRequestRoutes() }.start(wait = false)
    port = runBlocking { server.engine.resolvedConnectors().first().port }
  }

  @AfterEach
  fun stopServer() {
    server.stop(0, 0)
  }

  @Test
  fun `an undecodable cookie answers 400`() {
    assertThat(statusOf(get("/api/cookie", "Cookie: a=%zz"))).isEqualTo(400)
  }

  @Test
  fun `an undecodable form body answers 400`() {
    assertThat(statusOf(post("/api/form", "application/x-www-form-urlencoded", "a=%zz"))).isEqualTo(400)
  }

  @Test
  fun `an unparseable content type answers 400 on reading the header`() {
    assertThat(statusOf(post("/api/content-type", "json", "{}"))).isEqualTo(400)
  }

  private fun Application.malformedRequestRoutes() {
    installStatusPages(logger = mockk(relaxed = true), config = {})
    installJson(JsonFormat.Wire)
    routing {
      get("/api/cookie") { call.respondText(call.request.cookies["a"].toString()) }
      post("/api/form") { call.respondText(call.receiveParameters().entries().toString()) }
      post("/api/content-type") { call.respondText(call.request.contentType().toString()) }
    }
  }

  private fun get(path: String, vararg headers: String): String =
    "GET $path HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n" + headers.joinToString("") { "$it\r\n" } + "\r\n"

  private fun post(path: String, contentType: String, body: String): String =
    "POST $path HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\nContent-Type: $contentType\r\nContent-Length: ${body.toByteArray().size}\r\n\r\n$body"

  /** Sends [request] as raw bytes and reads the status code from the status line. */
  private fun statusOf(request: String): Int = Socket("127.0.0.1", port).use { socket ->
    socket.soTimeout = 5_000
    socket.getOutputStream().write(request.toByteArray(Charsets.ISO_8859_1))
    socket.getOutputStream().flush()
    socket.getInputStream().bufferedReader(Charsets.ISO_8859_1).readLine().split(" ")[1].toInt()
  }
}
