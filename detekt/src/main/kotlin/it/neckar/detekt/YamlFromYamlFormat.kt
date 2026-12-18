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

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtCallableReferenceExpression
import org.jetbrains.kotlin.psi.KtClassLiteralExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtSimpleNameExpression
import org.jetbrains.kotlin.psi.KtUserType

/**
 * Reports a kaml YAML format that is no constant of `YamlFormat` in `it.neckar.open.kotlin.serializers`, besides a foreign
 * format with a further setting that derives from `YamlFormat.Foreign` under `@ForeignFormat(sender = …)`.
 *
 * Every own YAML file is read and written by `YamlFormat.Strict`, so two files cannot drift apart. Reported are,
 * for `com.charleskorn.kaml.Yaml` under its imported name, an import alias, a star import or its fully qualified name:
 *
 * - `Yaml { … }`,
 * - `Yaml(base) { … }` with a base outside `YamlFormat`,
 * - `Yaml(YamlFormat.…) { … }` with any setting, unless an enclosing declaration carries `@ForeignFormat(sender = …)`,
 * - under `@ForeignFormat`, such a derivation from another base than `YamlFormat.Foreign`, or one setting `strictMode`,
 *   which `YamlFormat.Foreign` already sets,
 * - an import of a member of `YamlFormat`, a star import of it or an alias, since the format rules read the name
 *   `YamlFormat`,
 * - every use of the default instance besides `Yaml.parseToYamlNode`, which reads a node tree: a member such as
 *   `Yaml.decodeFromString` or `Yaml.default`, a callable reference `Yaml::decodeFromString` and `Yaml` passed as a value,
 * - a reference `::Yaml` to the builder.
 *
 * A declaration on [OwnFormatAllowlist] is exempt; a test hands its own allowlist. PSI-based, so it fires without type
 * resolution.
 */
class YamlFromYamlFormat(
  config: Config,
  ownFormatAllowlist: List<AllowlistedFormat>,
) : Rule(
  config,
  description = "A kaml YAML format is a constant of `YamlFormat`; only a foreign format derives from `YamlFormat.Foreign`.",
) {

  constructor(config: Config) : this(config, OwnFormatAllowlist)

  private val ownFormatDeclarations: Set<String> = ownFormatAllowlist.map { it.declaration }.toSet()

  override fun visitCallExpression(expression: KtCallExpression) {
    super.visitCallExpression(expression)

    val callee = expression.calleeExpression as? KtNameReferenceExpression ?: return
    if (callee.refersToKamlYaml().not()) return

    val (base, builder) = expression.formatBuilderCall(BuilderParameter)
    if (base == null) {
      reportUnlessAllowlisted(expression, "`Yaml { … }` builds a format of its own.")
      return
    }
    if (base.isYamlFormatProperty().not()) {
      reportUnlessAllowlisted(expression, "`Yaml(${base.text}) { … }` derives from a base outside `$YamlFormatName`.")
      return
    }

    val settings = builder.builderSettings()
    if (settings.isEmpty()) return
    if (expression.insideForeignFormat()) {
      reportForeignDerivation(expression, base, settings)
      return
    }

    reportUnlessAllowlisted(
      expression,
      "`Yaml(${base.text}) { … }` sets ${settings.joinToString { "`$it`" }}; a format of this repository is `$YamlFormatName.Strict` " +
        "itself, a foreign format derives from `$YamlFormatName.$ForeignPropertyName` under `@ForeignFormat(sender = \"…\")`.",
    )
  }

  private fun reportForeignDerivation(expression: KtCallExpression, base: KtExpression, settings: List<String>) {
    val problem = when {
      base.yamlFormatProperty() != ForeignPropertyName -> "derives a foreign format from `${base.text}`."
      StrictModeName in settings -> "sets `$StrictModeName`, which `$YamlFormatName.$ForeignPropertyName` fixes for every foreign format."
      else -> return
    }
    reportUnlessAllowlisted(expression, "`Yaml(${base.text}) { … }` $problem", fix = "Derive a foreign format with a further setting from `$YamlFormatName.$ForeignPropertyName`.")
  }

  override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
    super.visitDotQualifiedExpression(expression)

    if (expression.text == YamlFqName) {
      if (expression.parent.isValueUseOf(expression) && expression.insideImportOrPackage().not()) reportPassedAsValue(expression)
      return
    }

    val member = expression.selectorExpression.memberName() ?: return
    if (member == ParseToYamlNodeName || expression.receiverExpression.isKamlYamlInstance().not()) return
    reportUnlessAllowlisted(expression, "`${expression.text}` uses the default instance of kaml, which only `$YamlName.$ParseToYamlNodeName` may read.")
  }

  override fun visitCallableReferenceExpression(expression: KtCallableReferenceExpression) {
    super.visitCallableReferenceExpression(expression)

    val receiver = expression.receiverExpression ?: return
    if (expression.callableReference.getReferencedName() == ParseToYamlNodeName || receiver.isKamlYamlInstance().not()) return
    reportUnlessAllowlisted(expression, "`${expression.text}` uses the default instance of kaml, which only `$YamlName.$ParseToYamlNodeName` may read.")
  }

  override fun visitSimpleNameExpression(expression: KtSimpleNameExpression) {
    super.visitSimpleNameExpression(expression)

    if (expression !is KtNameReferenceExpression || expression.parent is KtDotQualifiedExpression) return
    if (expression.refersToKamlYaml().not()) return
    val parent = expression.parent
    if (parent is KtCallableReferenceExpression && parent.callableReference == expression) {
      reportUnlessAllowlisted(parent, "`${parent.text}` references the kaml builder, whose calls the rule cannot see.")
      return
    }
    if (parent.isValueUseOf(expression)) reportPassedAsValue(expression)
  }

  private fun reportPassedAsValue(expression: KtExpression) {
    reportUnlessAllowlisted(expression, "`${expression.text}` passes the default instance of kaml.")
  }

  /**
   * Whether this parent reads [child] as a value: neither the callee `Yaml { … }`, the receiver of `Yaml.member`, a callable
   * reference, a type nor a class literal.
   */
  private fun PsiElement.isValueUseOf(child: KtExpression): Boolean = when (this) {
    is KtCallExpression -> calleeExpression != child
    is KtDotQualifiedExpression -> receiverExpression != child
    is KtCallableReferenceExpression, is KtUserType, is KtClassLiteralExpression -> false
    else -> true
  }

  /** The name a selector `decodeFromString(…)` or `default` reads, null for another kind of selector. */
  private fun KtExpression?.memberName(): String? = when (this) {
    is KtCallExpression -> (calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
    is KtNameReferenceExpression -> getReferencedName()
    else -> null
  }

  /** Whether this receiver is the companion `com.charleskorn.kaml.Yaml`: fully qualified or under the name its file imports. */
  private fun KtExpression.isKamlYamlInstance(): Boolean = when (this) {
    is KtNameReferenceExpression -> getReferencedName() in containingKtFile.importedNamesOf(KamlPackage, YamlName)
    is KtDotQualifiedExpression -> text == YamlFqName
    else -> false
  }

  override fun visitImportDirective(importDirective: KtImportDirective) {
    super.visitImportDirective(importDirective)

    importDirective.qualifierDropFinding(YamlFormatName, YamlFormatFqName)?.let { report(it) }
  }

  private fun reportUnlessAllowlisted(element: KtElement, problem: String, fix: String = UseYamlFormat) {
    if (element.insideAllowlisted(ownFormatDeclarations)) return

    report(Finding(Entity.from(element), "$problem $fix"))
  }

  private fun KtNameReferenceExpression.refersToKamlYaml(): Boolean = refersTo(KamlPackage, YamlName)

  private fun KtExpression.isYamlFormatProperty(): Boolean = yamlFormatProperty() in YamlFormatPropertyNames

  companion object {
    private const val YamlName: String = "Yaml"
    private const val KamlPackage: String = "com.charleskorn.kaml"
    private const val YamlFqName: String = "$KamlPackage.$YamlName"
    private const val StrictModeName: String = "strictMode"
    private const val ParseToYamlNodeName: String = "parseToYamlNode"
    private const val BuilderParameter: String = "configure"

    private val UseYamlFormat: String = "Use a constant of `$YamlFormatName` from `$SerializersPackage` " +
      "(${YamlFormatPropertyNames.joinToString { "`$it`" }}); a foreign format uses `$YamlFormatName.$ForeignPropertyName` under `@ForeignFormat(sender = \"…\")`."
  }
}
