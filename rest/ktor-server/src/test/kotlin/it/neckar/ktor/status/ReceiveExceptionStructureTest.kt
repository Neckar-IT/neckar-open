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
import assertk.assertions.containsExactly
import assertk.assertions.isIn
import io.ktor.http.BadContentTypeFormatException
import io.ktor.http.URLDecodeException
import io.ktor.serialization.JsonConvertException
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.CannotTransformContentToTypeException
import io.ktor.server.plugins.MissingRequestParameterException
import io.ktor.server.plugins.ParameterConversionException
import io.ktor.server.plugins.PayloadTooLargeException
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.contentType
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.util.getOrFail
import io.ktor.utils.io.toByteArray
import it.neckar.ktor.installJson
import it.neckar.open.exceptions.CauseChain
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.test.utils.DisableLogging
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonDecodingException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.Socket
import kotlin.reflect.KClass
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The cause chain StatusPages receives for each malformed request, outermost exception first, sent over the wire against Netty.
 */
@DisableLogging
@OptIn(ExperimentalSerializationApi::class)
class ReceiveExceptionStructureTest {
  private lateinit var server: EmbeddedServer<*, *>
  private var port: Int = 0

  @BeforeEach
  fun startServer() {
    server = embeddedServer(Netty, port = 0) { causeChainRoutes() }.start(wait = false)
    port = runBlocking { server.engine.resolvedConnectors().first().port }
  }

  @AfterEach
  fun stopServer() {
    server.stop(0, 0)
  }

  @Test
  fun `an unreadable json body`() {
    assertThat(causeChainOf(post("/json", "application/json", """{"name": """))).containsExactly(
      BadRequestException::class,
      JsonConvertException::class,
      JsonDecodingException::class,
    )
  }

  @Test
  fun `a json body whose value class refuses its value`() {
    assertThat(causeChainOf(post("/json", "application/json", """{"name": " "}"""))).containsExactly(
      BadRequestException::class,
      JsonConvertException::class,
      JsonDecodingException::class,
      IllegalArgumentException::class,
    )
  }

  @Test
  fun `an empty json body`() {
    assertThat(causeChainOf(post("/json", "application/json", ""))).containsExactly(
      BadRequestException::class,
      JsonConvertException::class,
      JsonDecodingException::class,
    )
  }

  @Test
  fun `a json route receiving text`() {
    assertThat(causeChainOf(post("/json", "text/plain", "Anna"))).containsExactly(
      CannotTransformContentToTypeException::class,
    )
  }

  @Test
  fun `a json route receiving an unparseable content type`() {
    assertThat(causeChainOf(post("/json", "json", """{"name": "Anna"}"""))).containsExactly(
      BadRequestException::class,
      BadContentTypeFormatException::class,
    )
  }

  @Test
  fun `an unparseable content type read from the header`() {
    assertThat(causeChainOf(post("/content-type", "json", "{}"))).containsExactly(
      BadContentTypeFormatException::class,
    )
  }

  @Test
  fun `a json body whose content length is above the limit`() {
    assertThat(causeChainOf(post("/limited/json", "application/json", LargeJsonBody))).containsExactly(
      PayloadTooLargeException::class,
    )
  }

  /**
   * ContentNegotiation wraps the limit when it fails before the converter checks the body for content, and leaves it unwrapped when it
   * fails while the converter waits for the first byte; the order is a race inside the server.
   */
  @Test
  fun `a chunked json body above the limit`() {
    assertThat(causeChainOf(postChunked("/limited/json", "application/json", LargeJsonBody)))
      .isIn(
      listOf(
        PayloadTooLargeException::class,
        PayloadTooLargeException::class,
      ),
      listOf(
        BadRequestException::class,
        PayloadTooLargeException::class,
        PayloadTooLargeException::class,
      ),
    )
  }

  /** RequestBodyLimit hands bytes on per mebibyte, so the converter reads the first mebibyte and the limit fails inside the wrapping. */
  @Test
  fun `a chunked json body that crosses a limit above one mebibyte while it decodes`() {
    val firstSegment = chunkedHeader("/large-limit/json", "application/json") + chunk("""{"name": """" + "x".repeat(LargeLimit.toInt() * 3 / 4))
    val secondSegment = chunk("x".repeat(LargeLimit.toInt() / 2) + "\"}") + LastChunk
    assertThat(causeChainOf(firstSegment, secondSegment)).containsExactly(
      BadRequestException::class,
      PayloadTooLargeException::class,
      PayloadTooLargeException::class,
    )
  }

  @Test
  fun `a multipart body without boundary`() {
    assertThat(causeChainOf(post("/multipart", "multipart/form-data", "--$Boundary\r\n"))).containsExactly(
      IOException::class,
    )
  }

  @Test
  fun `a chunked text body above the limit`() {
    assertThat(causeChainOf(postChunked("/limited/text", "text/plain", LargeJsonBody))).containsExactly(
      PayloadTooLargeException::class,
      PayloadTooLargeException::class,
    )
  }

  @Test
  fun `a chunked multipart body above the limit`() {
    assertThat(causeChainOf(postChunked("/limited/multipart", "multipart/form-data; boundary=$Boundary", largeMultipartBody()))).containsExactly(
      PayloadTooLargeException::class,
      PayloadTooLargeException::class,
      PayloadTooLargeException::class,
    )
  }

  @Test
  fun `an undecodable form body`() {
    assertThat(causeChainOf(post("/form", "application/x-www-form-urlencoded", "a=%zz"))).containsExactly(
      URLDecodeException::class,
    )
  }

  @Test
  fun `an undecodable cookie`() {
    assertThat(causeChainOf(get("/cookie", "Cookie: a=%zz"))).containsExactly(
      URLDecodeException::class,
    )
  }

  @Test
  fun `a missing query parameter`() {
    assertThat(causeChainOf(get("/count"))).containsExactly(
      MissingRequestParameterException::class,
    )
  }

  @Test
  fun `an unconvertible query parameter`() {
    assertThat(causeChainOf(get("/count?count=twelve"))).containsExactly(
      ParameterConversionException::class,
      NumberFormatException::class,
    )
  }

  @Serializable
  @JvmInline
  value class Name(val value: String) {
    init {
      require(value.isNotBlank()) { "A name is not blank" }
    }
  }

  @Serializable
  data class Person(val name: Name)

  private fun Application.causeChainRoutes() {
    install(StatusPages) {
      exception<Throwable> { call, cause ->
        // A copy made by the stack trace recovery of kotlinx.coroutines, active in tests only, carries the _COROUTINE frames.
        val chain = CauseChain.of(cause).exceptions.filterNot { throwable -> throwable.stackTrace.any { it.className.startsWith("_COROUTINE") } }
        call.respondText(chain.joinToString("\n") { it::class.java.name })
      }
    }
    installJson(JsonFormat.Wire)
    routing {
      post("/json") { call.respondText(call.receive<Person>().toString()) }
      post("/content-type") { call.respondText(call.request.contentType().toString()) }
      post("/multipart") { call.respondText(readParts()) }
      post("/form") { call.respondText(call.receiveParameters().entries().toString()) }
      get("/cookie") { call.respondText(call.request.cookies["a"].toString()) }
      get("/count") { call.respondText(call.parameters.getOrFail<Int>("count").toString()) }
      route("/large-limit") {
        install(RequestBodyLimit) { bodyLimit { LargeLimit } }
        post("/json") { call.respondText(call.receive<Person>().toString()) }
      }
      route("/limited") {
        install(RequestBodyLimit) { bodyLimit { Limit } }
        post("/json") { call.respondText(call.receive<Person>().toString()) }
        post("/text") { call.respondText(call.receiveText()) }
        post("/multipart") { call.respondText(readParts()) }
      }
    }
  }

  private suspend fun io.ktor.server.routing.RoutingContext.readParts(): String {
    val sizes = mutableListOf<Int>()
    call.receiveMultipart().forEachPart { part ->
      if (part is PartData.FileItem) sizes += part.provider().toByteArray().size
      if (part is PartData.FormItem) sizes += part.value.length
      part.dispose()
    }
    return sizes.toString()
  }

  private fun largeMultipartBody(): String =
    "--$Boundary\r\nContent-Disposition: form-data; name=\"audio\"; filename=\"a.bin\"\r\nContent-Type: application/octet-stream\r\n\r\n" +
      "x".repeat(4 * Limit.toInt()) + "\r\n--$Boundary--\r\n"

  private fun get(path: String, vararg headers: String): String =
    "GET $path HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n" + headers.joinToString("") { "$it\r\n" } + "\r\n"

  private fun post(path: String, contentType: String, body: String): String =
    "POST $path HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\nContent-Type: $contentType\r\nContent-Length: ${body.toByteArray().size}\r\n\r\n$body"

  /** Without a Content-Length, RequestBodyLimit counts the bytes while the route reads them. */
  private fun postChunked(path: String, contentType: String, body: String): String = chunkedHeader(path, contentType) + chunk(body) + LastChunk

  private fun chunkedHeader(path: String, contentType: String): String =
    "POST $path HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\nContent-Type: $contentType\r\nTransfer-Encoding: chunked\r\n\r\n"

  private fun chunk(data: String): String = "${data.toByteArray().size.toString(16)}\r\n$data\r\n"

  /**
   * Sends each of [segments] as raw bytes, the next one after [SegmentPause], and reads the body of the response, which the StatusPages
   * handler fills with the cause chain.
   */
  private fun causeChainOf(vararg segments: String): List<KClass<out Throwable>> = Socket("127.0.0.1", port).use { socket ->
    socket.soTimeout = 5_000
    segments.forEachIndexed { index, segment ->
      if (index > 0) Thread.sleep(SegmentPause.inWholeMilliseconds)
      socket.getOutputStream().write(segment.toByteArray(Charsets.ISO_8859_1))
      socket.getOutputStream().flush()
    }
    socket.getInputStream().readBytes().toString(Charsets.ISO_8859_1).substringAfter("\r\n\r\n").lines()
      .map { className -> Class.forName(className).asSubclass(Throwable::class.java).kotlin }
  }

  private companion object {
    const val Limit: Long = 64
    const val LargeLimit: Long = 2L * 1024 * 1024
    const val Boundary: String = "boundary42"
    const val LastChunk: String = "0\r\n\r\n"
    val SegmentPause: Duration = 300.milliseconds
    val LargeJsonBody: String = """{"name": "${"x".repeat(4 * Limit.toInt())}"}"""
  }
}
