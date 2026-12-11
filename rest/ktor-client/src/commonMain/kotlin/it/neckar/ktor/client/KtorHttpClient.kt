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

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import it.neckar.logging.LoggerFactory
import it.neckar.logging.debug
import kotlin.time.Duration

/**
 * Creates a http client.
 *
 * ATTENTION: Sets expectSuccess to true
 *
 * [requestTimeout] bounds connect, socket and the whole request; a caller's own `install(HttpTimeout)` in [config] overrides it.
 */
fun createHttpClient(engine: HttpClientEngine?, clientName: String, requestTimeout: Duration, config: HttpClientConfig<*>.() -> Unit = {}): HttpClient {
  //A caller that has no engine of its own passes null: the engine then comes off the classpath.
  if (engine == null) {
    return createHttpClient(clientName, requestTimeout, config)
  }

  return HttpClient(engine) {
    defaultConfig(clientName, requestTimeout, config)
  }
}

fun <T : HttpClientEngineConfig> createHttpClient(engine: HttpClientEngineFactory<T>, clientName: String, requestTimeout: Duration, configBlock: HttpClientConfig<T>.() -> Unit = {}): HttpClient {
  return HttpClient(engine) {
    defaultConfig(clientName, requestTimeout, configBlock)
  }
}

/**
 * Default configuration that is called for every client
 */
private fun <T : HttpClientEngineConfig> HttpClientConfig<T>.defaultConfig(clientName: String, requestTimeout: Duration, config: HttpClientConfig<T>.() -> Unit) {
  //Call expect success first to allow overriding in the config block
  expectSuccess = true

  //Installed before config(): Ktor chains the blocks of a repeated install, so the caller's HttpTimeout values win.
  install(HttpTimeout) {
    requestTimeoutMillis = requestTimeout.inWholeMilliseconds
    connectTimeoutMillis = requestTimeout.inWholeMilliseconds
    socketTimeoutMillis = requestTimeout.inWholeMilliseconds
  }

  config()

  //Installed after config(): the chained block runs last and adds the defaults to the caller's configuration.
  install(ContentNegotiation) {
    json()
  }

  install(Logging) {
    logger = object : Logger {
      val internalLogger: it.neckar.logging.Logger = LoggerFactory.getLogger("ktor.http.client.$clientName")

      override fun log(message: String) {
        internalLogger.debug { message }
      }
    }
  }
}

/**
 * Creates an http client with the default configuration applied as well as the given configuration.
 *
 * See `setupTestClient` for setting up a client for tests.
 */
fun createHttpClient(clientName: String, requestTimeout: Duration, config: HttpClientConfig<*>.() -> Unit = {}): HttpClient {
  //No engine is handed over: Ktor picks the one on the classpath, and jvmMain's HttpClientJvm.FACTORY is private.
  return HttpClient {
    defaultConfig(clientName, requestTimeout, config)
  }
}
