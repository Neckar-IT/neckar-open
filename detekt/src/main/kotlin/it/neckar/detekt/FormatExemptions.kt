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

import dev.detekt.api.Entity
import dev.detekt.api.Finding
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotated
import org.jetbrains.kotlin.psi.KtAnnotatedExpression
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtCallableReferenceExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtLabeledExpression
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtPackageDirective
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtThisExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.parents

/**
 * A declaration whose format this repository defines and that a format rule exempts, and why.
 *
 * [declaration] is fully qualified; the exemption covers everything inside it.
 */
data class AllowlistedFormat(val declaration: String, val reason: String)

/**
 * Every own format that deviates from the strict defaults, shared by `UnknownKeysOnlyFromForeignSender`,
 * `JsonFromJsonFormat` and `YamlFromYamlFormat`. A reason says why the format cannot be a constant of `JsonFormat` or
 * `YamlFormat` or a plain derivation of one.
 */
val OwnFormatAllowlist: List<AllowlistedFormat> = listOf(
  AllowlistedFormat(
    declaration = "it.neckar.deployments.log.DeliveryLogJson",
    reason = "Delivery-log events are stored payloads the service reads after a newer writer added a field.",
  ),
  AllowlistedFormat(
    declaration = "it.neckar.open.container.ContainerFormat",
    reason = "meta/type is a stored document an older reader opens after a newer minor added a field.",
  ),
  AllowlistedFormat(
    declaration = "it.neckar.gradle.report.events.BuildResultReportReading.Companion.EnvelopeFormat",
    reason = "Reads only `schemaVersion` of a `build-result.json` written by any commit's build; the strict decode follows only for the current version.",
  ),
  AllowlistedFormat(
    declaration = "it.neckar.ksp.spec.harvest.SpecHarvestProcessor",
    reason = "A KSP processor depends on `annotations` and `units` alone, so `JsonFormat` is out of reach.",
  ),
  AllowlistedFormat(
    declaration = "it.neckar.ksp.spec.harvest.model.SpecHarvestResult.Companion.load",
    reason = "A KSP processor depends on `annotations` and `units` alone, so `JsonFormat` is out of reach.",
  ),
  AllowlistedFormat(
    declaration = "it.neckar.worktreehud.state.stateJson",
    reason = "A worktree-hud state file is read by every version of its major; a newer minor adds a field.",
  ),
)

private const val ForeignFormatName: String = "ForeignFormat"

internal const val JsonFormatName: String = "JsonFormat"

internal const val SerializersPackage: String = "it.neckar.open.kotlin.serializers"

internal const val JsonFormatFqName: String = "$SerializersPackage.$JsonFormatName"

/** The property of `JsonFormat` and of `YamlFormat` that drops unknown keys, for a format a foreign sender defines. */
internal const val ForeignPropertyName: String = "Foreign"

internal const val IgnoreUnknownKeysName: String = "ignoreUnknownKeys"

/** The properties of `JsonFormat` by name: the rules run without type resolution and see only the source text. */
internal val JsonFormatPropertyNames: List<String> = listOf("Wire", "WirePretty", "WithDefaults", "WithDefaultsPretty", ForeignPropertyName)

internal const val YamlFormatName: String = "YamlFormat"

internal const val YamlFormatFqName: String = "$SerializersPackage.$YamlFormatName"

/** The properties of `YamlFormat` by name: the rules run without type resolution and see only the source text. */
internal val YamlFormatPropertyNames: List<String> = listOf("Strict", ForeignPropertyName)

/**
 * Whether an enclosing declaration carries `@ForeignFormat` with a sender: a non-blank literal or any constant.
 */
internal fun KtElement.insideForeignFormat(): Boolean = parents.filterIsInstance<KtAnnotated>().any { declaration ->
  declaration.annotationEntries.any { it.isForeignFormatWithSender() }
}

/** Whether this element is part of an import or the package directive, where a name is no use of it. */
internal fun KtElement.insideImportOrPackage(): Boolean = parents.any { it is KtImportDirective || it is KtPackageDirective }

/** Whether an enclosing declaration is one of [declarations], given fully qualified. */
internal fun KtElement.insideAllowlisted(declarations: Set<String>): Boolean {
  return parents.filterIsInstance<KtNamedDeclaration>().any { it.fqName?.asString() in declarations }
}

/**
 * The `JsonFormat` property this expression reads, `Wire` for `JsonFormat.Wire` and its fully qualified form; `null`
 * for any other expression.
 */
internal fun KtExpression.jsonFormatProperty(): String? = formatProperty(JsonFormatName, JsonFormatFqName)

/**
 * The `YamlFormat` property this expression reads, `Strict` for `YamlFormat.Strict` and its fully qualified form; `null`
 * for any other expression.
 */
internal fun KtExpression.yamlFormatProperty(): String? = formatProperty(YamlFormatName, YamlFormatFqName)

private fun KtExpression.formatProperty(formatName: String, formatFqName: String): String? {
  val qualified = this as? KtDotQualifiedExpression ?: return null
  val receiver = qualified.receiverExpression.text
  if (receiver != formatName && receiver != formatFqName) return null
  return (qualified.selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
}

/**
 * The field an assignment in a builder lambda sets, `name = …` or `this.name = …`; `null` for any other statement.
 */
internal fun KtExpression.assignedField(): String? {
  if (this !is KtBinaryExpression || operationToken != KtTokens.EQ) return null
  val target = left
  val field = if (target is KtDotQualifiedExpression && target.receiverExpression is KtThisExpression) target.selectorExpression else target
  return (field as? KtNameReferenceExpression)?.getReferencedName()
}

/** The base and the builder of a call `Json(from) { … }` or `Yaml(from) { … }`. */
internal data class FormatBuilderCall(val base: KtExpression?, val builder: KtExpression?)

/**
 * Positional arguments in the parentheses fill `from` and [builderParameter] in order, a trailing lambda [builderParameter]:
 * `builderAction` for `Json`, `configure` for `Yaml`.
 */
internal fun KtCallExpression.formatBuilderCall(builderParameter: String): FormatBuilderCall {
  val arguments = valueArguments
  val namedParameters = arguments.mapNotNull { it.getArgumentName()?.asName?.asString() }
  val positional = arguments.filter { it.getArgumentName() == null && it !is KtLambdaArgument }
  val byPosition = listOf(FromParameter, builderParameter).filterNot { it in namedParameters }.zip(positional)
  fun argument(parameter: String): KtValueArgument? = arguments.firstOrNull { it.getArgumentName()?.asName?.asString() == parameter }
    ?: byPosition.firstOrNull { it.first == parameter }?.second
  val builder = argument(builderParameter) ?: arguments.firstOrNull { it is KtLambdaArgument }
  return FormatBuilderCall(base = argument(FromParameter)?.getArgumentExpression(), builder = builder?.getArgumentExpression())
}

/**
 * Every setting of a builder: the field of an assignment in its lambda, the text of any other statement, and the text of a
 * builder that is no lambda.
 */
internal fun KtExpression?.builderSettings(): List<String> {
  if (this == null) return emptyList()
  val lambda = unwrapLambda() ?: return listOf(text)
  return lambda.bodyExpression?.statements.orEmpty().map { it.assignedField() ?: it.text }
}

/** The lambda this expression is, also behind a label `config@{ … }` or an annotation; `null` for any other expression. */
private fun KtExpression?.unwrapLambda(): KtLambdaExpression? = when (this) {
  is KtLambdaExpression -> this
  is KtLabeledExpression -> baseExpression.unwrapLambda()
  is KtAnnotatedExpression -> baseExpression.unwrapLambda()
  else -> null
}

/** Whether this reference names the class [simpleName] of [packageName]: fully qualified, or under a name its file imports it with. */
internal fun KtNameReferenceExpression.refersTo(packageName: String, simpleName: String): Boolean {
  val selector: KtExpression = parent as? KtCallExpression ?: this
  val qualified = selector.parent as? KtQualifiedExpression
  if (qualified != null && qualified.selectorExpression == selector) {
    return qualified is KtDotQualifiedExpression && getReferencedName() == simpleName && qualified.receiverExpression.text == packageName
  }
  val reference = parent as? KtCallableReferenceExpression
  if (reference != null && reference.callableReference == this && reference.receiverExpression != null) return false
  return getReferencedName() in containingKtFile.importedNamesOf(packageName, simpleName)
}

/**
 * The names the imports of this file give the class [simpleName] of [packageName]. A star import counts only while no
 * explicit import brings in another class of that name or renames this one.
 */
internal fun KtFile.importedNamesOf(packageName: String, simpleName: String): Set<String> {
  val fqName = "$packageName.$simpleName"
  val explicit = importDirectives.filter { it.isAllUnder.not() }
  val names = explicit.filter { it.importPath?.pathStr == fqName }.map { it.aliasName ?: simpleName }.toMutableSet()
  val other = explicit.any { it.importPath?.pathStr != fqName && (it.aliasName ?: it.importPath?.importedName?.asString()) == simpleName }
  val renamed = explicit.any { it.importPath?.pathStr == fqName && it.aliasName != null }
  val starImported = importDirectives.any { it.isAllUnder && it.importPath?.pathStr == "$packageName.*" }
  val starImportReaches = starImported && (other || renamed).not()
  if (starImportReaches) names.add(simpleName)
  return names
}

/**
 * The finding for an import that lets code read [formatName] without its qualifier: a member, star or alias import of
 * [formatFqName]; `null` for any other import. A star import ends its path in `.*`, so it counts as a member import.
 */
internal fun KtImportDirective.qualifierDropFinding(formatName: String, formatFqName: String): Finding? {
  val path = importPath?.pathStr ?: return null
  val dropsQualifier = path.startsWith("$formatFqName.") || (path == formatFqName && aliasName != null)
  if (dropsQualifier.not()) return null

  return Finding(
    Entity.from(this),
    "`$text` lets code read a format without the qualifier `$formatName`, which the format rules read. Import `$formatFqName` and write `$formatName.<property>`.",
  )
}

private const val FromParameter: String = "from"

private fun KtAnnotationEntry.isForeignFormatWithSender(): Boolean {
  if (shortName?.asString() != ForeignFormatName) return false
  val sender = valueArguments.firstOrNull()?.getArgumentExpression() ?: return false
  if (sender !is KtStringTemplateExpression) return true
  return sender.entries.joinToString(separator = "") { it.text }.isNotBlank()
}
