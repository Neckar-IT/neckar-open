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
package it.neckar.detekt

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Test

class UnknownKeysOnlyFromForeignSenderTest {

  private val rule = UnknownKeysOnlyFromForeignSender(Config.empty)

  @Test
  fun `flags strictMode false without a foreign sender`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml

      object CatalogParser {
        private val yaml = Yaml { strictMode = false }
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("strictMode = false")
  }

  @Test
  fun `flags ignoreUnknownKeys true without a foreign sender`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      private val ProtocolJson: Json = Json {
        ignoreUnknownKeys = true
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("ignoreUnknownKeys = true")
  }

  @Test
  fun `passes strictMode false on a declaration naming its foreign sender`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.annotations.ForeignFormat

      @ForeignFormat(sender = "pnpm, which owns pnpm-workspace.yaml")
      private val yaml = Yaml { strictMode = false }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes ignoreUnknownKeys true inside a class naming its foreign sender`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json
      import it.neckar.open.annotations.ForeignFormat

      @ForeignFormat(sender = "GitLab webhooks")
      class WebhookParser {
        fun parse(text: String): Any {
          val json = Json { ignoreUnknownKeys = true }
          return json.parseToJsonElement(text)
        }
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags JsonFormat Foreign without a foreign sender, also fully qualified`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat

      fun parse(text: String): Payload = JsonFormat.Foreign.decodeFromString(text)
      val stored = it.neckar.open.kotlin.serializers.JsonFormat.Foreign
      """.trimIndent(),
    )

    assertThat(findings).hasSize(2)
    assertThat(findings[0].message).contains("`JsonFormat.Foreign` drops unknown keys")
  }

  @Test
  fun `passes JsonFormat Foreign under a foreign sender and its own declaration`() {
    val findings = rule.lint(
      """
      package it.neckar.open.kotlin.serializers

      import it.neckar.open.annotations.ForeignFormat
      import kotlinx.serialization.json.Json

      object JsonFormat {
        val Foreign: Json = Json(from = Wire) {
          ignoreUnknownKeys = true
        }
      }

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = JsonFormat.Foreign
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags YamlFormat Foreign without a foreign sender and passes it under one and in its own declaration`() {
    val findings = rule.lint(
      """
      package it.neckar.open.kotlin.serializers

      import com.charleskorn.kaml.Yaml
      import it.neckar.open.annotations.ForeignFormat

      object YamlFormat {
        val Foreign: Yaml = Yaml(Strict) {
          strictMode = false
        }
      }

      @ForeignFormat(sender = "pnpm")
      val PnpmYaml: Yaml = YamlFormat.Foreign

      fun parse(text: String): Workspace = it.neckar.open.kotlin.serializers.YamlFormat.Foreign.decodeFromString(serializer(), text)
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`YamlFormat.Foreign` drops unknown keys")
  }

  @Test
  fun `flags a derivation from JsonFormat Foreign without a foreign sender and leaves a member import to JsonFromJsonFormat`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import it.neckar.open.kotlin.serializers.JsonFormat.Foreign
      import kotlinx.serialization.json.Json

      val ProtocolJson: Json = Json(from = JsonFormat.Foreign) { explicitNulls = false }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`JsonFormat.Foreign` drops unknown keys")
  }

  @Test
  fun `flags JsonIgnoreUnknownKeys without a foreign sender and passes it on a class naming one`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import kotlinx.serialization.Serializable
      import kotlinx.serialization.json.JsonIgnoreUnknownKeys

      @JsonIgnoreUnknownKeys
      @Serializable
      data class OwnRecord(val name: String)

      @ForeignFormat(sender = "MongoDB")
      @JsonIgnoreUnknownKeys
      @Serializable
      data class ServerStatus(val version: String)
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`@JsonIgnoreUnknownKeys` drops unknown keys")
  }

  @Test
  fun `flags ignoreUnknownKeys under another annotation with an argument`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      @Suppress("MagicNumber")
      private val ProtocolJson: Json = Json { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags a foreign sender left blank`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json
      import it.neckar.open.annotations.ForeignFormat

      @ForeignFormat(sender = "")
      private val GitLabJson: Json = Json { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `passes a declaration on the allowlist`() {
    val findings = rule.lint(
      """
      package it.neckar.softwarefactory.spec.parser

      import com.charleskorn.kaml.Yaml

      enum class SpecStrictness(val yaml: Yaml) {
        Strict(Yaml { strictMode = true }),
        Tolerant(Yaml { strictMode = false }),
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes the strict settings`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import kotlinx.serialization.json.Json

      private val yaml = Yaml { strictMode = true }
      private val json = Json { ignoreUnknownKeys = false }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags ignoreUnknownKeys true assigned through this`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      private val ProtocolJson: Json = Json {
        this.ignoreUnknownKeys = true
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags ignoreUnknownKeys true as a named argument and passes a sender given as a constant`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat

      val strict = configure(ignoreUnknownKeys = true)

      @ForeignFormat(sender = PnpmSender)
      val foreign = configure(ignoreUnknownKeys = true)
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("ignoreUnknownKeys = true")
  }

  @Test
  fun `flags a ForeignFormat without a sender`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json
      import it.neckar.open.annotations.ForeignFormat

      @ForeignFormat
      private val GitLabJson: Json = Json { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags the neighbour of an allowlisted declaration`() {
    val findings = rule.lint(
      """
      package it.neckar.softwarefactory.spec.parser

      import com.charleskorn.kaml.Yaml

      enum class SpecStrictness(val yaml: Yaml) {
        Tolerant(Yaml { strictMode = false }),
        Lenient(Yaml { strictMode = false }),
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].entity.signature).contains("Lenient")
  }
}
