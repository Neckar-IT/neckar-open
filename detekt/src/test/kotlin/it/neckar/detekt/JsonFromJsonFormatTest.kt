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

class JsonFromJsonFormatTest {

  private val rule = JsonFromJsonFormat(Config.empty)

  @Test
  fun `passes every JsonFormat constant and a derivation from each`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val formats: List<Json> = listOf(JsonFormat.Wire, JsonFormat.WirePretty, JsonFormat.WithDefaults, JsonFormat.WithDefaultsPretty, JsonFormat.Foreign)
      val wire: Json = Json(from = JsonFormat.Wire) { serializersModule = module }
      val wirePretty: Json = Json(JsonFormat.WirePretty) { serializersModule = module }
      val withDefaults: Json = Json(from = it.neckar.open.kotlin.serializers.JsonFormat.WithDefaults) { serializersModule = module }
      val withDefaultsPretty: Json = Json(from = JsonFormat.WithDefaultsPretty, builderAction = { classDiscriminator = "kind" })
      fun write(value: String): String = JsonFormat.Wire.encodeToString(value)
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes a derived format setting only serializersModule and classDiscriminator`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val ChartConfigurationJson: Json = Json(from = JsonFormat.Wire) {
        serializersModule = chartConfigurationModule
        this.classDiscriminator = "kind"
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes a derived format with another field on a declaration naming its foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = Json(from = JsonFormat.Foreign) {
        explicitNulls = false
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a foreign format deriving from Wire and passes ignoreUnknownKeys on Wire on the allowlist`() {
    val rule = JsonFromJsonFormat(Config.empty, listOf(AllowlistedFormat("StoredJson", "test")))
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = Json(from = JsonFormat.Wire) { ignoreUnknownKeys = true }
      val StoredJson: Json = Json(from = JsonFormat.Wire) { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("derives a foreign format from `JsonFormat.Wire`")
  }

  @Test
  fun `flags a foreign format deriving from another base than Foreign or repeating ignoreUnknownKeys`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "Migadu")
      val MigaduJson: Json = Json(from = JsonFormat.WithDefaults) { explicitNulls = false }

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = Json(from = JsonFormat.Foreign) { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(2)
    assertThat(findings[0].message).contains("derives a foreign format from `JsonFormat.WithDefaults`")
    assertThat(findings[1].message).contains("sets `ignoreUnknownKeys`, which `JsonFormat.Foreign` fixes for every foreign format")
  }

  @Test
  fun `flags ignoreUnknownKeys on Wire outside a foreign sender as a setting a derived format leaves alone`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val ProtocolJson: Json = Json(from = JsonFormat.Wire) { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("sets `ignoreUnknownKeys`; a derived format sets only")
  }

  @Test
  fun `flags a member import, a star import and an alias of JsonFormat`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import it.neckar.open.kotlin.serializers.JsonFormat.Foreign
      import it.neckar.open.kotlin.serializers.JsonFormat.*
      import it.neckar.open.kotlin.serializers.JsonFormat as Formats
      """.trimIndent(),
    )

    assertThat(findings).hasSize(3)
    assertThat(findings[0].message).contains("without the qualifier `JsonFormat`")
  }

  @Test
  fun `passes a derivation setting only a derivable field from Wire under a foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "GitLab")
      class GitLabClient {
        private val eventJson: Json = Json(from = JsonFormat.Wire) { classDiscriminator = "object_kind" }
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a derived format with another field without a foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val LogJson: Json = Json(from = JsonFormat.Wire) {
        serializersModule = logModule
        prettyPrint = true
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`prettyPrint`")
  }

  @Test
  fun `flags a derived format with a foreign sender left blank`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = " ")
      val GitLabJson: Json = Json(from = JsonFormat.Wire) { explicitNulls = false }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags a Json builder`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      class IssueOpenEvent {
        private val json: Json = Json { ignoreUnknownKeys = false }
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`Json { … }`")
  }

  @Test
  fun `flags a Json builder on a declaration naming its foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = Json { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags a derived format with a base outside JsonFormat`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      val BaseJson: Json = createBase()
      val DerivedJson: Json = Json(BaseJson) { serializersModule = module }
      val NamedJson: Json = Json(from = Json.Default) { serializersModule = module }
      """.trimIndent(),
    )

    // NamedJson reports the derivation and the default instance it derives from.
    assertThat(findings).hasSize(3)
    assertThat(findings[0].message).contains("`Json(BaseJson) { … }`")
  }

  @Test
  fun `flags every use of the default instance`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      fun roundTrip(text: String): Any {
        val element = Json.parseToJsonElement(text)
        val decoded = Json.decodeFromString<Result>(text)
        val encoded = Json.encodeToString(decoded)
        return listOf(element, encoded, Json.Default)
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("`Json.parseToJsonElement`")
    assertThat(findings[3].message).contains("`Json.Default`")
  }

  @Test
  fun `ignores a Json of another library`() {
    val findings = rule.lint(
      """
      import com.example.Json

      val value = Json { indent = 2 }
      val text = Json.encodeToString(value)
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes a declaration on the allowlist and flags its neighbour`() {
    val allowlisted = AllowlistedFormat(declaration = "it.example.LegacyFormat", reason = "test")
    val rule = JsonFromJsonFormat(Config.empty, ownFormatAllowlist = listOf(allowlisted))

    val findings = rule.lint(
      """
      package it.example

      import kotlinx.serialization.json.Json

      object LegacyFormat {
        val json: Json = Json { encodeDefaults = true }
        fun read(text: String): Any = Json.parseToJsonElement(text)
      }

      object CurrentFormat {
        val json: Json = Json { encodeDefaults = true }
      }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].entity.signature).contains("CurrentFormat")
  }

  @Test
  fun `flags a derived format calling a helper in its builder`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val LegacyJson: Json = Json(from = JsonFormat.Wire) { defaultJsonConfiguration() }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`defaultJsonConfiguration()`")
  }

  @Test
  fun `flags a field assigned through this and through a named builder`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val ThisJson: Json = Json(from = JsonFormat.Wire) { this.prettyPrint = true }
      val NamedJson: Json = Json(from = JsonFormat.Wire, builderAction = { explicitNulls = false })
      val OtherReceiverJson: Json = Json(from = JsonFormat.Wire) { other.serializersModule = module }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(3)
    assertThat(findings[0].message).contains("`prettyPrint`")
    assertThat(findings[1].message).contains("`explicitNulls`")
    assertThat(findings[2].message).contains("`other.serializersModule = module`")
  }

  @Test
  fun `flags Json under an alias and its fully qualified name, and leaves the name the alias hides from a star import`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.*
      import kotlinx.serialization.json.Json as KJson

      val AliasJson = KJson { encodeDefaults = true }
      val OtherJson = Json { encodeDefaults = true }
      val QualifiedJson = kotlinx.serialization.json.Json { encodeDefaults = true }
      val text = KJson.encodeToString(value)
      val other = kotlinx.serialization.json.Json.Default
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("`Json { … }`")
    assertThat(findings[1].message).contains("`Json { … }`")
    assertThat(findings[2].message).contains("`Json.encodeToString`")
    assertThat(findings[3].message).contains("`Json.Default`")
  }

  @Test
  fun `flags a chained call on the default instance once`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json

      val text = Json.Default.encodeToString(value)
      val decoded = Json.decodeFromString<Result>(text)
      """.trimIndent(),
    )

    assertThat(findings).hasSize(2)
    assertThat(findings[0].message).contains("`Json.Default`")
    assertThat(findings[1].message).contains("`Json.decodeFromString`")
  }

  @Test
  fun `passes a foreign sender given as a constant`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = GitLabSender)
      val GitLabJson: Json = Json(from = JsonFormat.Foreign) { explicitNulls = false }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a labeled builder lambda and a builder that is no lambda`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val LabeledJson: Json = Json(JsonFormat.Wire) config@{ prettyPrint = true }
      val ReferenceJson: Json = Json(from = JsonFormat.Wire, builderAction = ::legacyConfiguration)
      val LabeledBuilderJson: Json = Json config@{ encodeDefaults = true }
      val PositionalReferenceJson: Json = Json(JsonFormat.Wire, ::legacyConfiguration)
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("`prettyPrint`")
    assertThat(findings[1].message).contains("`::legacyConfiguration`")
    assertThat(findings[2].message).contains("`Json { … }`")
    assertThat(findings[3].message).contains("`::legacyConfiguration`")
  }

  @Test
  fun `flags the default instance passed as a value`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.StringFormat
      import kotlinx.serialization.json.Json

      val format: StringFormat = Json
      fun encode(value: Result): String = with(Json) { encodeToString(value) }
      val encoder = Json::encodeToString
      val qualified: StringFormat = kotlinx.serialization.json.Json
      val qualifiedEncoder = kotlinx.serialization.json.Json::encodeToString
      """.trimIndent(),
    )

    assertThat(findings).hasSize(5)
    assertThat(findings[0].message).contains("`Json` passes the default instance")
  }

  @Test
  fun `ignores Json as a type, a class literal and other JSON names`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.Json
      import kotlinx.serialization.json.Json.Default
      import kotlinx.serialization.json.JsonObject

      class Holder(val json: Json) {
        val qualifiedObject = kotlinx.serialization.json.buildJsonObject { put("a", 1) }
        val type = Json::class
        val qualifiedType = kotlinx.serialization.json.Json::class
        val empty = JsonObject(emptyMap())
        fun write(value: Result): String = json.encodeToString(value)
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `ignores another Json imported next to the kotlinx star import`() {
    val findings = rule.lint(
      """
      import com.example.Json
      import kotlinx.serialization.json.*

      val value = Json { indent = 2 }
      val text = Json.encodeToString(value)
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `passes a derivation inside a class naming its foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "Keycloak")
      class KeycloakClient {
        private val json: Json = Json(from = JsonFormat.Foreign) { explicitNulls = false }
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags Json under a star import`() {
    val findings = rule.lint(
      """
      import kotlinx.serialization.json.*

      val StarJson = Json { encodeDefaults = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `flags a base outside JsonFormat under a foreign sender`() {
    val findings = rule.lint(
      """
      import it.neckar.open.annotations.ForeignFormat
      import kotlinx.serialization.json.Json

      @ForeignFormat(sender = "GitLab")
      val GitLabJson: Json = Json(BaseJson) { ignoreUnknownKeys = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("base outside `JsonFormat`")
  }

  @Test
  fun `maps a named and a positional argument to from and builderAction`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.JsonFormat
      import kotlinx.serialization.json.Json

      val NamedBaseJson: Json = Json(from = JsonFormat.Wire, ::legacyConfiguration)
      val NamedBuilderJson: Json = Json(JsonFormat.Wire, builderAction = { prettyPrint = true })
      val PassingJson: Json = Json(JsonFormat.Wire, builderAction = { serializersModule = module })
      """.trimIndent(),
    )

    assertThat(findings).hasSize(2)
    assertThat(findings[0].message).contains("`::legacyConfiguration`")
    assertThat(findings[1].message).contains("`prettyPrint`")
  }
}
