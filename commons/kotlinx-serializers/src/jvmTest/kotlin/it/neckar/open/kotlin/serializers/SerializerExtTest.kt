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
package it.neckar.open.kotlin.serializers

import assertk.all
import assertk.assertFailure
import assertk.assertions.cause
import assertk.assertions.hasMessage
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SerializerExtTest {
  @Test
  fun `a JSON file with a rejected value throws a SerializationException naming the file`(@TempDir directory: File) {
    val file = directory.resolve("percentage.json").apply { writeText("""{"value":101}""") }

    assertFailure { Json.deserializeJsonFile<Percentage>(file) }.isInstanceOf<SerializationException>().all {
      hasMessage("Could not deserialize ${file.absolutePath}")
      cause().isNotNull().isInstanceOf<IllegalArgumentException>()
    }
  }

  @Test
  fun `a JSON file refused by a check throws a SerializationException naming the file`(@TempDir directory: File) {
    val file = directory.resolve("headline.json").apply { writeText("""{"text":""}""") }

    assertFailure { Json.deserializeJsonFile<Headline>(file) }.isInstanceOf<SerializationException>().all {
      hasMessage("Could not deserialize ${file.absolutePath}")
      cause().isNotNull().isInstanceOf<IllegalStateException>()
    }
  }

  @Serializable
  private data class Headline(val text: String) {
    init {
      check(text.isNotEmpty()) { "Headline is empty" }
    }
  }

  @Serializable
  private data class Percentage(val value: Int) {
    init {
      require(value in 0..100) { "Percentage out of range: $value" }
    }
  }
}
