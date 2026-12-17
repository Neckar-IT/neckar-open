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
  fun `passes every YamlFormat constant, a derivation from each and the default instance`() {
    val findings = rule.lint(
      """
      import com.charleskorn.kaml.PolymorphismStyle
      import com.charleskorn.kaml.Yaml
      import it.neckar.open.kotlin.serializers.YamlFormat

      val formats: List<Yaml> = listOf(YamlFormat.Strict, YamlFormat.Foreign, YamlFormat.RepositoryFile, YamlFormat.RepositoryFileDoubleQuoted)
      val catalog: Yaml = Yaml(YamlFormat.RepositoryFile) { polymorphismStyle = PolymorphismStyle.Property }
      val ledger: Yaml = Yaml(it.neckar.open.kotlin.serializers.YamlFormat.Strict, builderAction = { codePointLimit = 1024 })
      fun parse(text: String): YamlNode = Yaml.parseToYamlNode(text)
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags an own format under the imported name, an alias, a star import and the fully qualified name`() {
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

    assertThat(findings).hasSize(3)
    assertThat(findings[0].message).contains("`Yaml(base) { … }` derives from a base outside `YamlFormat`.")
  }

  @Test
  fun `ignores a Yaml call of another library`() {
    val findings = rule.lint(
      """
      import org.example.Yaml

      val other = Yaml { indent = 2 }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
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
