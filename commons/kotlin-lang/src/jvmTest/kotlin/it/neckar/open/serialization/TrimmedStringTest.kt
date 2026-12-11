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
package it.neckar.open.serialization

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import it.neckar.open.kotlin.lang.ValueClassString
import it.neckar.open.kotlin.serializers.JsonFormat
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline
import org.junit.jupiter.api.Test

class TrimmedStringTest {
  @Serializable
  private data class TrimmedHolder(val value: TrimmedString)

  @Serializable
  private data class NullableHolder(val value: TrimmedStringOrNull = null)

  @Test
  fun `trims surrounding whitespace on decode`() {
    val decoded = JsonFormat.Wire.decodeFromString<TrimmedHolder>("""{"value":"  Anna  "}""")
    assertThat(decoded.value).isEqualTo("Anna")
  }

  @Test
  fun `trimmed string allows blank values`() {
    val decoded = JsonFormat.Wire.decodeFromString<TrimmedHolder>("""{"value":"   "}""")
    assertThat(decoded.value).isEqualTo("")
  }

  @Test
  fun `trimmed string keeps inner whitespace`() {
    val decoded = JsonFormat.Wire.decodeFromString<TrimmedHolder>("""{"value":"  Anna  Müller  "}""")
    assertThat(decoded.value).isEqualTo("Anna  Müller")
  }

  @Test
  fun `encode of TrimmedString is unchanged`() {
    val encoded = JsonFormat.Wire.encodeToString(TrimmedHolder.serializer(), TrimmedHolder("Anna"))
    assertThat(encoded).isEqualTo("""{"value":"Anna"}""")
  }

  @Test
  fun `nullable trimmed string trims valid input`() {
    val decoded = JsonFormat.Wire.decodeFromString<NullableHolder>("""{"value":"  Anna  "}""")
    assertThat(decoded.value).isEqualTo("Anna")
  }

  @Test
  fun `nullable trimmed string collapses whitespace-only to null`() {
    val decoded = JsonFormat.Wire.decodeFromString<NullableHolder>("""{"value":"   "}""")
    assertThat(decoded.value).isNull()
  }

  @Test
  fun `nullable trimmed string collapses empty string to null`() {
    val decoded = JsonFormat.Wire.decodeFromString<NullableHolder>("""{"value":""}""")
    assertThat(decoded.value).isNull()
  }

  @Test
  fun `nullable trimmed string keeps explicit null`() {
    val decoded = JsonFormat.Wire.decodeFromString<NullableHolder>("""{"value":null}""")
    assertThat(decoded.value).isNull()
  }

  @Test
  fun `nullable trimmed string keeps default null when property is absent`() {
    val decoded = JsonFormat.Wire.decodeFromString<NullableHolder>("""{}""")
    assertThat(decoded.value).isNull()
  }

  @Test
  fun `encode of TrimmedStringOrNull preserves null`() {
    val encoded = JsonFormat.WithDefaults.encodeToString(NullableHolder.serializer(), NullableHolder(null))
    assertThat(encoded).isEqualTo("""{"value":null}""")
  }

  @Test
  fun `encode of TrimmedStringOrNull preserves value`() {
    val encoded = JsonFormat.Wire.encodeToString(NullableHolder.serializer(), NullableHolder("Anna"))
    assertThat(encoded).isEqualTo("""{"value":"Anna"}""")
  }

  @Test
  fun `trimmed value class runs its init check on the trimmed value`() {
    val decoded = JsonFormat.Wire.decodeFromString<ShortNameHolder>("""{"value":"  Anna  "}""")
    assertThat(decoded.value).isEqualTo(ShortName("Anna"))
  }

  @Test
  fun `trimmed value class rejects a value that is blank after trim`() {
    assertFailure { JsonFormat.Wire.decodeFromString<ShortNameHolder>("""{"value":"   "}""") }.isInstanceOf(IllegalArgumentException::class)
  }

  @Test
  fun `encode of a trimmed value class writes its value`() {
    val encoded = JsonFormat.Wire.encodeToString(ShortNameHolder.serializer(), ShortNameHolder(ShortName("Anna")))
    assertThat(encoded).isEqualTo("""{"value":"Anna"}""")
  }

  @Test
  fun `trimmed value class keeps the descriptor of the value class`() {
    assertThat(ShortNameHolder.serializer().descriptor.getElementDescriptor(0)).isEqualTo(ShortName.serializer().descriptor)
  }

  @Serializable
  @JvmInline
  private value class ShortName(override val value: String) : ValueClassString {
    init {
      require(value.isNotBlank()) { "Name must not be blank" }
      require(value.length <= 4) { "Name has ${value.length} characters, at most 4 are allowed" }
    }
  }

  private object TrimmedShortNameSerializer : TrimmedValueClassStringSerializer<ShortName>(ShortName.serializer().descriptor, ::ShortName)

  @Serializable
  private data class ShortNameHolder(@Serializable(with = TrimmedShortNameSerializer::class) val value: ShortName)
}
