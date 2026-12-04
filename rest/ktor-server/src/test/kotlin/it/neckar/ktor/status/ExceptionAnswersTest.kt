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
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.MissingRequestParameterException
import io.ktor.server.plugins.ParameterConversionException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import it.neckar.open.exceptions.PermissionDeniedException
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.reflect.KClass

class ExceptionAnswersTest {
  @Test
  fun `the answer for the most specific registered class wins`() {
    val answers = answersFor(listOf(RuntimeException::class, IllegalArgumentException::class))

    assertThat(answers.answerFor(NumberFormatException("twelve"))?.type).isEqualTo(IllegalArgumentException::class)
    assertThat(answers.answerFor(IllegalStateException("state"))?.type).isEqualTo(RuntimeException::class)
  }

  @Test
  fun `an exception without a registered class has no answer`() {
    val answers = answersFor(listOf(IllegalArgumentException::class))

    assertThat(answers.answerFor(IOException("io"))).isNull()
  }

  @Test
  fun `a second answer for the same class replaces the first`() {
    val answers = ExceptionAnswers()
    var answered = ""
    answers.exception<IOException> { _, _ -> answered = "first" }
    answers.exception<IOException> { _, _ -> answered = "second" }

    testApplication {
      routing {
        get("/") {
          answers.answerFor(IOException("io"))!!.respond(call, IOException("io"))
          call.respondText(answered)
        }
      }
      assertThat(client.get("/").bodyAsText()).isEqualTo("second")
    }
  }

  /**
   * For a single exception, [ExceptionAnswers.answerFor] chooses the class the StatusPages plugin of Ktor chooses. A change of
   * that choice in a Ktor release fails this test.
   */
  @Test
  fun `chooses the class the StatusPages plugin of Ktor chooses`() = testApplication {
    application {
      install(StatusPages) {
        RegisteredClasses.forEach { type ->
          @Suppress("UNCHECKED_CAST")
          exception(type as KClass<Throwable>) { call, _ -> call.respondText(type.java.name) }
        }
      }
      routing {
        get("/{index}") {
          throw Samples[call.parameters["index"]!!.toInt()]
        }
      }
    }
    val answers = answersFor(RegisteredClasses)

    Samples.forEachIndexed { index, sample ->
      val chosenByKtor = client.get("/$index").bodyAsText()
      assertThat(answers.answerFor(sample)?.type?.java?.name, sample::class.java.name).isNotNull().isEqualTo(chosenByKtor)
    }
  }

  companion object {
    private val RegisteredClasses: List<KClass<out Throwable>> = listOf(
      Throwable::class,
      Exception::class,
      RuntimeException::class,
      IllegalArgumentException::class,
      BadRequestException::class,
      ParameterConversionException::class,
      PermissionDeniedException::class,
    )

    private val Samples: List<Throwable> = listOf(
      NumberFormatException("twelve"),
      ParameterConversionException("count", "Int"),
      MissingRequestParameterException("count"),
      BadRequestException("bad"),
      PermissionDeniedException("denied"),
      IllegalStateException("state"),
      IOException("io"),
      StackOverflowError(),
    )

    private fun answersFor(types: List<KClass<out Throwable>>): ExceptionAnswers {
      return ExceptionAnswers().apply {
        @Suppress("UNCHECKED_CAST")
        types.forEach { type -> exception(type as KClass<Throwable>) { _, _ -> } }
      }
    }
  }
}
