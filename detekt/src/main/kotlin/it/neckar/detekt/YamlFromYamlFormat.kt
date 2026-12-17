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
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression

/**
 * Reports a kaml YAML format that neither is a constant of `YamlFormat` in `it.neckar.open.kotlin.serializers` nor derives
 * from one.
 *
 * Every format starts from the configuration of its purpose, so two files of one purpose cannot drift apart. Reported are,
 * for `com.charleskorn.kaml.Yaml` under its imported name, an import alias, a star import or its fully qualified name:
 *
 * - `Yaml { … }`,
 * - `Yaml(base) { … }` with a base outside `YamlFormat`,
 * - an import of a member of `YamlFormat`, a star import of it or an alias, since the format rules read the name
 *   `YamlFormat`.
 *
 * The default instance `Yaml`, as in `Yaml.parseToYamlNode`, equals `YamlFormat.Strict` and stays allowed. A declaration
 * on [OwnFormatAllowlist] is exempt; a test hands its own allowlist. PSI-based, so it fires without type resolution.
 */
class YamlFromYamlFormat(
  config: Config,
  ownFormatAllowlist: List<AllowlistedFormat>,
) : Rule(
  config,
  description = "A kaml YAML format is a constant of `YamlFormat` or derives from one with `Yaml(YamlFormat.…) { … }`.",
) {

  constructor(config: Config) : this(config, OwnFormatAllowlist)

  private val ownFormatDeclarations: Set<String> = ownFormatAllowlist.map { it.declaration }.toSet()

  override fun visitCallExpression(expression: KtCallExpression) {
    super.visitCallExpression(expression)

    val callee = expression.calleeExpression as? KtNameReferenceExpression ?: return
    if (callee.refersToKamlYaml().not()) return

    // The base is the one argument besides the builder, positional or named.
    val base: KtExpression? = expression.valueArguments
      .filterNot { it is KtLambdaArgument || it.getArgumentExpression() is KtLambdaExpression }
      .firstOrNull()?.getArgumentExpression()

    when {
      base == null -> reportUnlessAllowlisted(expression, "`Yaml { … }` builds a format of its own.")
      base.yamlFormatProperty() !in YamlFormatPropertyNames -> reportUnlessAllowlisted(expression, "`Yaml(${base.text}) { … }` derives from a base outside `$YamlFormatName`.")
    }
  }

  override fun visitImportDirective(importDirective: KtImportDirective) {
    super.visitImportDirective(importDirective)

    val path = importDirective.importPath?.pathStr ?: return
    // A star import ends its path in `.*`, so it counts as a member import.
    val dropsQualifier = path.startsWith("$YamlFormatFqName.") || (path == YamlFormatFqName && importDirective.aliasName != null)
    if (dropsQualifier.not()) return

    report(
      Finding(
        Entity.from(importDirective),
        "`${importDirective.text}` lets code read a format without the qualifier `$YamlFormatName`, which the format rules read. " +
          "Import `$YamlFormatFqName` and write `$YamlFormatName.<property>`.",
      ),
    )
  }

  private fun reportUnlessAllowlisted(element: KtElement, problem: String) {
    if (element.insideAllowlisted(ownFormatDeclarations)) return

    report(Finding(Entity.from(element), "$problem $UseYamlFormat"))
  }

  /**
   * Whether this reference names `com.charleskorn.kaml.Yaml`: fully qualified, or under the name its file imports it with.
   */
  private fun KtNameReferenceExpression.refersToKamlYaml(): Boolean {
    val name = getReferencedName()
    val selector: KtExpression = parent as? KtCallExpression ?: this
    val qualified = selector.parent as? KtDotQualifiedExpression
    if (qualified != null && qualified.selectorExpression == selector) return name == YamlName && qualified.receiverExpression.text == KamlPackage
    return name in containingKtFile.namesOfKamlYaml()
  }

  /**
   * The names the imports of this file give `com.charleskorn.kaml.Yaml`. A star import counts only while no explicit import
   * brings in another `Yaml` or renames this one: an explicit import wins over a star import, and an alias hides the
   * original name.
   */
  private fun KtFile.namesOfKamlYaml(): Set<String> {
    val explicit = importDirectives.filter { it.isAllUnder.not() }
    val names = explicit.filter { it.importPath?.pathStr == YamlFqName }.map { it.aliasName ?: YamlName }.toMutableSet()
    val otherYaml = explicit.any { it.importPath?.pathStr != YamlFqName && (it.aliasName ?: it.importPath?.importedName?.asString()) == YamlName }
    val renamed = explicit.any { it.importPath?.pathStr == YamlFqName && it.aliasName != null }
    if (otherYaml.not() && renamed.not() && importDirectives.any { it.isAllUnder && it.importPath?.pathStr == "$KamlPackage.*" }) names.add(YamlName)
    return names
  }

  companion object {
    private const val YamlName: String = "Yaml"
    private const val KamlPackage: String = "com.charleskorn.kaml"
    private const val YamlFqName: String = "$KamlPackage.$YamlName"

    private val UseYamlFormat: String = "Use a constant of `$YamlFormatName` from `$SerializersPackage` " +
      "(${YamlFormatPropertyNames.joinToString { "`$it`" }}) or derive from one with `Yaml($YamlFormatName.Strict) { … }`; " +
      "a foreign format uses `$YamlFormatName.$ForeignPropertyName` under `@ForeignFormat(sender = \"…\")`."
  }
}
