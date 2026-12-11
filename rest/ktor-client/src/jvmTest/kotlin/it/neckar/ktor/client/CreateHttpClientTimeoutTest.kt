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
package it.neckar.ktor.client

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isLessThan
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import it.neckar.open.time.monotonicTimeSource
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Runs against a real socket and the CIO engine, the way a production client reaches its timeout.
 */
class CreateHttpClientTimeoutTest {
  private lateinit var serverSocket: ServerSocket

  @BeforeEach
  fun startSlowServer() {
    serverSocket = ServerSocket(0)
  }

  @AfterEach
  fun stopSlowServer() {
    serverSocket.close()
  }

  @Test
  suspend fun `a request that keeps receiving bytes ends after the requestTimeout`() {
    trickle(byteEvery = 100.milliseconds, bytes = 30)

    createHttpClient(CIO, "timeout-test", requestTimeout = 500.milliseconds).use { client ->
      val start = monotonicTimeSource.markNow()

      assertFailure { client.get("http://localhost:${serverSocket.localPort}/").bodyAsText() }.isInstanceOf(HttpRequestTimeoutException::class)
      assertThat(start.elapsedNow()).isLessThan(1.seconds)
    }
  }

  @Test
  suspend fun `the HttpTimeout of the caller wins over the requestTimeout`() {
    answerAfter(1.seconds)

    createHttpClient(CIO, "timeout-test", requestTimeout = 500.milliseconds) {
      install(HttpTimeout) {
        requestTimeoutMillis = 5.seconds.inWholeMilliseconds
        socketTimeoutMillis = 5.seconds.inWholeMilliseconds
      }
    }.use { client ->
      assertThat(client.get("http://localhost:${serverSocket.localPort}/").bodyAsText()).isEqualTo("late")
    }
  }

  /** Answers at once and then sends one byte of the body every [byteEvery], so the socket timeout never fires. */
  private fun trickle(byteEvery: Duration, bytes: Int) {
    val _ = thread(isDaemon = true) {
      serverSocket.accept().use { socket ->
        socket.getInputStream().read(ByteArray(4096))
        val output = socket.getOutputStream()
        output.write("HTTP/1.1 200 OK\r\nContent-Length: $bytes\r\nConnection: close\r\n\r\n".toByteArray())
        output.flush()
        repeat(bytes) {
          Thread.sleep(byteEvery.inWholeMilliseconds)
          output.write('a'.code)
          output.flush()
        }
      }
    }
  }

  private fun answerAfter(delay: Duration) {
    val _ = thread(isDaemon = true) {
      serverSocket.accept().use { socket ->
        socket.getInputStream().read(ByteArray(4096))
        Thread.sleep(delay.inWholeMilliseconds)
        socket.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 4\r\nConnection: close\r\n\r\nlate".toByteArray())
        socket.getOutputStream().flush()
      }
    }
  }
}
