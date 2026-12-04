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

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class JsonFormatTest {

  @Serializable
  private data class Book(val title: String, val subtitle: String? = null, val pages: Int = 0, val isbn: String?)

  private val faust: Book = Book("Faust", null, 0, null)

  private val everyFormat: List<Json> = listOf(JsonFormat.Wire, JsonFormat.WirePretty, JsonFormat.WithDefaults, JsonFormat.WithDefaultsPretty)

  @Test
  fun `Wire omits values equal to their default and writes null`() {
    assertThat(JsonFormat.Wire.encodeToString(Book.serializer(), faust)).isEqualTo("""{"title":"Faust","isbn":null}""")
  }

  @Test
  fun `WirePretty indents the Wire content by two spaces`() {
    assertThat(JsonFormat.WirePretty.encodeToString(Book.serializer(), faust)).isEqualTo(
      """
      {
        "title": "Faust",
        "isbn": null
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `WithDefaults carries every value`() {
    assertThat(JsonFormat.WithDefaults.encodeToString(Book.serializer(), faust))
      .isEqualTo("""{"title":"Faust","subtitle":null,"pages":0,"isbn":null}""")
  }

  @Test
  fun `WithDefaultsPretty indents the WithDefaults content by two spaces`() {
    assertThat(JsonFormat.WithDefaultsPretty.encodeToString(Book.serializer(), faust)).isEqualTo(
      """
      {
        "title": "Faust",
        "subtitle": null,
        "pages": 0,
        "isbn": null
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `every format reads both layouts`() {
    val compact = JsonFormat.WithDefaults.encodeToString(Book.serializer(), faust)
    val indented = JsonFormat.WithDefaultsPretty.encodeToString(Book.serializer(), faust)

    for (format: Json in everyFormat) {
      assertThat(format.decodeFromString(Book.serializer(), compact)).isEqualTo(faust)
      assertThat(format.decodeFromString(Book.serializer(), indented)).isEqualTo(faust)
    }
  }

  @Test
  fun `an unknown key fails in every format`() {
    for (format: Json in everyFormat) {
      assertFailure {
        format.decodeFromString(Book.serializer(), """{"title":"Faust","isbn":null,"author":"Goethe"}""")
      }.isInstanceOf<SerializationException>()
    }
  }
}
