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

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtValueArgument

/**
 * Reports a decoder that drops unknown keys — `strictMode = false` (kaml), `ignoreUnknownKeys = true`,
 * `@JsonIgnoreUnknownKeys` or `JsonFormat.Foreign` (kotlinx.serialization JSON), `YamlFormat.Foreign` (kaml) — unless the
 * format comes from a sender outside this repository.
 *
 * A format this repository defines parses strictly: a misspelt key fails with file and key instead of vanishing.
 * Two ways out, both explicit:
 *
 * - an enclosing declaration carries `@ForeignFormat(sender = "…")` with a non-blank sender, or
 * - an enclosing declaration is on [OwnFormatAllowlist], which names why the format of this repository stays
 *   lenient there.
 *
 * The rule does not look at the library of the setting: a parameter `strictMode = false` of any call counts.
 *
 * PSI-based, so it fires without type resolution. Reported is each setting with a literal value as named argument or as
 * assignment, also through `this.`, as in `Json { ignoreUnknownKeys = true }`; a value from a variable stays unseen.
 * `JsonFormat.Foreign` and `YamlFormat.Foreign` are recognised as written or fully qualified; their own declarations are exempt.
 */
class UnknownKeysOnlyFromForeignSender(config: Config) : Rule(
  config,
  description = "A decoder dropping unknown keys names the foreign sender of its format with `@ForeignFormat`; a format of this repository parses strictly.",
) {

  override fun visitArgument(argument: KtValueArgument) {
    super.visitArgument(argument)

    val name = argument.getArgumentName()?.asName?.asString() ?: return
    val lenientValue = LenientSettings.firstOrNull { it.name == name } ?: return
    if (argument.getArgumentExpression().isBooleanLiteral(lenientValue.value).not()) return

    reportUnlessExempt(argument, "`${lenientValue.name} = ${lenientValue.value}`")
  }

  override fun visitBinaryExpression(expression: KtBinaryExpression) {
    super.visitBinaryExpression(expression)

    val name = expression.assignedField() ?: return
    val lenientValue = LenientSettings.firstOrNull { it.name == name } ?: return
    if (expression.right.isBooleanLiteral(lenientValue.value).not()) return

    reportUnlessExempt(expression, "`$name = ${lenientValue.value}`")
  }

  override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
    super.visitDotQualifiedExpression(expression)

    val formatName: String = when {
      expression.jsonFormatProperty() == ForeignPropertyName -> JsonFormatName
      expression.yamlFormatProperty() == ForeignPropertyName -> YamlFormatName
      else -> return
    }
    if (expression.insideImportOrPackage()) return

    reportUnlessExempt(expression, "`$formatName.$ForeignPropertyName`")
  }

  override fun visitAnnotationEntry(annotationEntry: KtAnnotationEntry) {
    super.visitAnnotationEntry(annotationEntry)

    if (annotationEntry.shortName?.asString() != JsonIgnoreUnknownKeysName) return

    reportUnlessExempt(annotationEntry, "`@$JsonIgnoreUnknownKeysName`")
  }

  private fun reportUnlessExempt(element: KtElement, setting: String) {
    if (element.insideForeignFormat() || element.insideAllowlisted(ExemptDeclarations)) return

    report(
      Finding(
        Entity.from(element),
        "$setting drops unknown keys, so a misspelt key vanishes. Parse a format of this " +
          "repository strictly; for a format from outside, name its sender with `@ForeignFormat(sender = \"…\")` " +
          "from `it.neckar.open.annotations` on the declaration.",
      ),
    )
  }

  private fun KtExpression?.isBooleanLiteral(value: Boolean): Boolean = this is KtConstantExpression && text == value.toString()

  /** A decoder setting that drops unknown keys when it holds [value]. */
  private data class LenientSetting(val name: String, val value: Boolean)

  companion object {
    private const val JsonIgnoreUnknownKeysName: String = "JsonIgnoreUnknownKeys"

    /**
     * [OwnFormatAllowlist], `JsonFormat.Foreign` and `YamlFormat.Foreign`, which drop unknown keys for every foreign sender.
     */
    private val ExemptDeclarations: Set<String> = OwnFormatAllowlist.map { it.declaration }.toSet() +
      "$JsonFormatFqName.$ForeignPropertyName" + "$YamlFormatFqName.$ForeignPropertyName"

    private val LenientSettings: List<LenientSetting> = listOf(
      LenientSetting(name = "strictMode", value = false),
      LenientSetting(name = IgnoreUnknownKeysName, value = true),
    )
  }
}
