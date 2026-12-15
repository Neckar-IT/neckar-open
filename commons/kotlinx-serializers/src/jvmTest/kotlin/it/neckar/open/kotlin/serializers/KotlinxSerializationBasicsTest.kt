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

import assertk.*
import assertk.assertions.*
import it.neckar.open.serialization.roundTrip
import it.neckar.open.test.utils.isJsonEqualTo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

/**
 *
 */
class KotlinxSerializationBasicsTest {
  @Test
  fun testNonBackingFields() {
    roundTrip(Example(a = 3, b = 4), encoder = JsonFormat.WithDefaultsPretty) {
      //language=JSON
      """
        {
          "a" : 3,
          "b" : 4,
          "the-sum" : 7,
          "sumNoAnnotation" : 7
        }
      """.trimIndent()
    }
  }

  @Test
  fun testOverwriteFieldWithInitializer() {
    val example = JsonFormat.Wire.decodeFromString<Example>(
      //language=JSON
      """
        {
          "a" : 3,
          "b" : 4,
          "the-sum" : 79,
          "sumNoAnnotation" : 89
        }
      """.trimIndent()
    )

    assertThat(example.a).isEqualTo(3)
    assertThat(example.b).isEqualTo(4)
    assertThat(example.sum).isEqualTo(79)
    assertThat(example.sumNoAnnotation).isEqualTo(89)
  }

  @Serializable
  private data class Example(
    val a: Int,
    val b: Int,
  ) {
    @SerialName("the-sum")
    val sum: Int = a + b
    val sumNoAnnotation: Int = a + b
  }

  @Test
  fun testEncodeDefaults() {
    val json = Json {
      prettyPrint = true
      prettyPrintIndent = "  "
      encodeDefaults = true
      explicitNulls = false
    }

    //ATTENTION! Nickname is missing
    assertThat(json.encodeToString(UserProfile(id = "the-id", nickname = null))).isJsonEqualTo(
      //language=JSON
      """
        {
          "id" : "the-id",
          "country" : "DE",
          "avatarUrl" : "https://my-default-url"
        }
      """.trimIndent()
    )
  }

  /**
   * Contains all possible combinations of nullable and default values
   *
   * Corresponding TS type:
   * ```ts
   * export interface UserProfile {
   *   id: string;
   *   nickname: string | null;
   *   displayName?: string | null;
   *   country?: string;
   *   avatarUrl?: string | null;
   * }
   * ```
   */
  @Serializable
  private data class UserProfile(
    val id: String,
    val nickname: String?,
    val displayName: String? = null,
    val country: String = "DE",
    val avatarUrl: String? = "https://my-default-url",
  )
}
