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

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotated
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtPackageDirective
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtThisExpression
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
    declaration = "it.neckar.softwarefactory.spec.parser.SpecStrictness.Tolerant",
    reason = "The viewer renders a spec carrying an unknown key; `specLint` reads `Strict`.",
  ),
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
    declaration = "it.neckar.monitoring.dashboards.HostFile",
    reason = "Reads `hostname` and `availability` of an `expected-containers.yaml`, whose containers `ExpectedContainersParser` of deploy-check reads strictly.",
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
internal val YamlFormatPropertyNames: List<String> = listOf("Strict", "RepositoryFile", "RepositoryFileDoubleQuoted", ForeignPropertyName)

/**
 * Whether an enclosing declaration carries `@ForeignFormat` with a sender: a non-blank literal or any constant.
 */
internal fun KtElement.insideForeignFormat(): Boolean = parents.filterIsInstance<KtAnnotated>().any { declaration ->
  declaration.annotationEntries.any { it.isForeignFormatWithSender() }
}

/** Whether this element is part of an import or the package directive, where a name is no use of it. */
internal fun KtElement.insideImportOrPackage(): Boolean = parents.any { it is KtImportDirective || it is KtPackageDirective }

/** Whether this element or an enclosing declaration is one of [declarations], given fully qualified. */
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

private fun KtAnnotationEntry.isForeignFormatWithSender(): Boolean {
  if (shortName?.asString() != ForeignFormatName) return false
  val sender = valueArguments.firstOrNull()?.getArgumentExpression() ?: return false
  if (sender !is KtStringTemplateExpression) return true
  return sender.entries.joinToString(separator = "") { it.text }.isNotBlank()
}
