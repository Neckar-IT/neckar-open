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

class YamlFromYamlFormatTest {

  private val rule = YamlFromYamlFormat(Config.empty)

  @Test
  fun `passes every YamlFormat constant`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.kotlin.serializers.YamlFormat

      val formats: List<Yaml> = listOf(YamlFormat.Strict, it.neckar.open.kotlin.serializers.YamlFormat.Foreign)
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags an own format under the imported name, an alias and the fully qualified name`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import com.charleskorn.kaml.Yaml as Kaml

      val strict: Yaml = Yaml { strictMode = true }
      val aliased: Yaml = Kaml { encodeDefaults = false }
      val qualified = com.charleskorn.kaml.Yaml { breakScalarsAt = 40 }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(3)
    assertThat(findings[0].message).contains("`Yaml { … }` builds a format of its own.")
  }

  @Test
  fun `flags an own format through a star import`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.*

      val strict: Yaml = Yaml { strictMode = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
  }

  @Test
  fun `passes a Yaml another import brings in, another type qualifies or an alias hides from the kaml star import`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.*
      import org.example.Yaml

      val other = Yaml { indent = 2 }
      """.trimIndent(),
    )
    val qualifiedElsewhere = rule.lint(
      """
      import com.charleskorn.kaml.Yaml

      val builder = Other::Yaml
      """.trimIndent(),
    )
    val aliased = rule.lint(
      """
      import com.charleskorn.kaml.*
      import com.charleskorn.kaml.Yaml as Kaml

      val other = Yaml { indent = 2 }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
    assertThat(qualifiedElsewhere).isEmpty()
    assertThat(aliased).isEmpty()
  }

  @Test
  fun `flags a derivation from a base outside YamlFormat`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.kotlin.serializers.YamlFormat

      private val base: Yaml = YamlFormat.Strict
      val derived: Yaml = Yaml(base) { encodeDefaults = false }
      val fromDefault: Yaml = Yaml(Yaml) { encodeDefaults = false }
      val fromUnknown: Yaml = Yaml(YamlFormat.Lenient) { encodeDefaults = false }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("`Yaml(base) { … }` derives from a base outside `YamlFormat`.")
  }

  @Test
  fun `flags every derivation outside a foreign format`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.kotlin.serializers.YamlFormat

      val quoted: Yaml = Yaml(YamlFormat.Strict) { singleLineStringStyle = SingleLineStringStyle.DoubleQuoted }
      val schema: Yaml = Yaml(YamlFormat.Strict) {
        polymorphismPropertyName = "kind"
        serializersModule = InventoryModule
      }
      val limited: Yaml = Yaml(it.neckar.open.kotlin.serializers.YamlFormat.Foreign, configure = { codePointLimit = 1024 })
      val lenient: Yaml = Yaml(YamlFormat.Strict) { strictMode = false }
      val passedBuilder: Yaml = Yaml(YamlFormat.Strict, configure)
      val namedBuilderFirst: Yaml = Yaml(configure = configure, from = YamlFormat.Strict)
      val namedLambda: Yaml = Yaml(YamlFormat.Strict, configure = { strictMode = false })
      val labeled: Yaml = Yaml(YamlFormat.Strict) config@{ strictMode = false }
      val annotated: Yaml = Yaml(YamlFormat.Strict) @Suppress("x") { strictMode = false }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(9)
    assertThat(findings[0].message).contains("`Yaml(YamlFormat.Strict) { … }` sets `singleLineStringStyle`; a format of this repository is `YamlFormat.Strict` itself")
    assertThat(findings[1].message).contains("sets `polymorphismPropertyName`, `serializersModule`;")
    assertThat(findings[2].message).contains("sets `codePointLimit`;")
    assertThat(findings[3].message).contains("sets `strictMode`;")
    assertThat(findings[4].message).contains("sets `configure`;")
    assertThat(findings[5].message).contains("sets `configure`;")
    assertThat(findings[6].message).contains("sets `strictMode`;")
    assertThat(findings[7].message).contains("sets `strictMode`;")
    assertThat(findings[8].message).contains("sets `strictMode`;")
  }

  @Test
  fun `passes a foreign format deriving from Foreign and flags one from Strict or setting strictMode`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.kotlin.serializers.YamlFormat

      @ForeignFormat(sender = "pnpm")
      val workspace: Yaml = Yaml(YamlFormat.Foreign) { breakScalarsAt = 120 }

      @ForeignFormat(sender = "pnpm")
      val fromStrict: Yaml = Yaml(YamlFormat.Strict) { breakScalarsAt = 120 }

      @ForeignFormat(sender = "pnpm")
      val repeated: Yaml = Yaml(YamlFormat.Foreign) { strictMode = false }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(2)
    assertThat(findings[0].message).contains("derives a foreign format from `YamlFormat.Strict`.")
    assertThat(findings[1].message).contains("sets `strictMode`, which `YamlFormat.Foreign` fixes for every foreign format.")
  }

  @Test
  fun `flags every use of the default instance besides parseToYamlNode`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import com.charleskorn.kaml.YamlNode

      val node: YamlNode = Yaml.parseToYamlNode("a: 1")
      val nodeReference = Yaml::parseToYamlNode
      val decoded: Settings = Yaml.decodeFromString(Settings.serializer(), "a: 1")
      val default: Yaml = Yaml.default
      val qualified: String = com.charleskorn.kaml.Yaml.encodeToString(Settings.serializer(), settings)
      val reference = Yaml::decodeFromString
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("uses the default instance of kaml, which only `Yaml.parseToYamlNode` may read.")
  }

  @Test
  fun `flags the default instance passed as a value and the builder reference, and passes the name as a type`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.Yaml
      import com.charleskorn.kaml.Yaml as Kaml

      fun format(yaml: Yaml): Yaml = yaml
      val passed: Yaml = format(Yaml)
      val assigned: Yaml = Kaml
      val qualified: Yaml = format(com.charleskorn.kaml.Yaml)
      val type = Yaml::class
      val builder = ::Yaml
      """.trimIndent(),
    )

    assertThat(findings).hasSize(4)
    assertThat(findings[0].message).contains("`Yaml` passes the default instance of kaml.")
    assertThat(findings[3].message).contains("`::Yaml` references the kaml builder")
  }

  @Test
  fun `flags a member, star or alias import of YamlFormat`() {
    val findings = rule.lint(
      """
      import it.neckar.open.kotlin.serializers.YamlFormat.Strict
      import it.neckar.open.kotlin.serializers.YamlFormat.*
      import it.neckar.open.kotlin.serializers.YamlFormat as Formats
      """.trimIndent(),
    )

    assertThat(findings).hasSize(3)
  }

  @Test
  fun `passes a declaration on the allowlist and flags its neighbour`() {
    val rule = YamlFromYamlFormat(Config.empty, ownFormatAllowlist = listOf(AllowlistedFormat(declaration = "it.example.LegacyYaml", reason = "test")))
    val findings = rule.lint(
      """
      package it.example

      import com.charleskorn.kaml.Yaml

      val LegacyYaml: Yaml = Yaml { strictMode = false }
      val OtherYaml: Yaml = Yaml { strictMode = true }
      """.trimIndent(),
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("Use a constant of `YamlFormat`")
  }
}
