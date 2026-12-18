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
 * Reports a kotlinx.serialization JSON instance that is no constant of `JsonFormat` in
 * `it.neckar.open.kotlin.serializers`.
 *
 * Writer, reader and every serialization test of a format share one constant, so their bytes cannot drift apart.
 * Reported are, for `kotlinx.serialization.json.Json` under its imported name, an import alias, a star import or its
 * fully qualified name:
 *
 * - `Json { … }`,
 * - `Json(from) { … }` with a base outside `JsonFormat`,
 * - `Json(from = JsonFormat.…) { … }` with a statement besides an assignment of a field in [DerivableFields], or with a
 *   builder other than a lambda, unless an enclosing declaration carries `@ForeignFormat(sender = …)`,
 * - under `@ForeignFormat`, such a derivation from another base than `JsonFormat.Foreign`, or one setting
 *   `ignoreUnknownKeys`, which `JsonFormat.Foreign` already sets,
 * - an import of a member of `JsonFormat`, a star import of it or an alias, since the format rules read the name
 *   `JsonFormat`,
 * - every use of the default instance: a member such as `Json.encodeToString` or `Json.Default`, a callable reference
 *   `Json::encodeToString` and `Json` passed as a value,
 * - a reference `::Json` to the builder.
 *
 * A declaration on [OwnFormatAllowlist] is exempt; a test hands its own allowlist. PSI-based, so it fires without
 * type resolution.
 */
class JsonFromJsonFormat(
  config: Config,
  ownFormatAllowlist: List<AllowlistedFormat>,
) : Rule(
  config,
  description = "A kotlinx.serialization JSON instance is a constant of `JsonFormat`, or derives from one and sets " +
    "only `serializersModule` and `classDiscriminator`; a format naming its foreign sender with `@ForeignFormat` derives " +
    "further settings from `JsonFormat.Foreign`.",
) {

  constructor(config: Config) : this(config, OwnFormatAllowlist)

  private val ownFormatDeclarations: Set<String> = ownFormatAllowlist.map { it.declaration }.toSet()

  override fun visitCallExpression(expression: KtCallExpression) {
    super.visitCallExpression(expression)

    val callee = expression.calleeExpression as? KtNameReferenceExpression ?: return
    if (callee.refersToKotlinxJson().not()) return

    val (base, builder) = expression.formatBuilderCall(BuilderParameter)
    if (base == null) {
      reportUnlessAllowlisted(expression, "`Json { … }` builds a format of its own.")
      return
    }
    if (base.isJsonFormatProperty().not()) {
      reportUnlessAllowlisted(expression, "`Json(${base.text}) { … }` derives from a base outside `$JsonFormatName`.")
      return
    }

    val otherSettings = builder.builderSettings() - DerivableFields.toSet()
    if (otherSettings.isEmpty()) return
    if (expression.insideForeignFormat()) {
      reportForeignDerivation(expression, base, otherSettings)
      return
    }

    reportUnlessAllowlisted(
      expression,
      "`Json(${base.text}) { … }` sets ${otherSettings.joinToString { "`$it`" }}; a derived format sets only " +
        "${DerivableFields.joinToString(" and ") { "`$it`" }}; a foreign format derives from `$JsonFormatName.$ForeignPropertyName` under `@ForeignFormat(sender = \"…\")`.",
    )
  }

  private fun reportForeignDerivation(expression: KtCallExpression, base: KtExpression, otherSettings: List<String>) {
    val problem = when {
      base.jsonFormatProperty() != ForeignPropertyName -> "derives a foreign format from `${base.text}`."
      IgnoreUnknownKeysName in otherSettings -> "sets `$IgnoreUnknownKeysName`, which `$JsonFormatName.$ForeignPropertyName` fixes for every foreign format."
      else -> return
    }
    reportUnlessAllowlisted(expression, "`Json(${base.text}) { … }` $problem", fix = "Derive a foreign format with a further setting from `$JsonFormatName.$ForeignPropertyName`.")
  }

  override fun visitImportDirective(importDirective: KtImportDirective) {
    super.visitImportDirective(importDirective)

    importDirective.qualifierDropFinding(JsonFormatName, JsonFormatFqName)?.let { report(it) }
  }

  override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
    super.visitDotQualifiedExpression(expression)

    if (expression.text == JsonFqName) {
      val parent = expression.parent
      val usedAsValue = (parent is KtDotQualifiedExpression && parent.receiverExpression == expression).not() &&
        parent !is KtClassLiteralExpression && expression.insideImportOrPackage().not()
      if (usedAsValue) reportUnlessAllowlisted(expression, "`$JsonFqName` passes the default instance of kotlinx.serialization.")
      return
    }

    val receiver = expression.receiverExpression
    val isDefaultInstance = when (receiver) {
      is KtNameReferenceExpression -> receiver.refersToKotlinxJson()
      is KtDotQualifiedExpression -> receiver.text == JsonFqName
      else -> false
    }
    if (isDefaultInstance.not()) return
    if (expression.insideImportOrPackage()) return

    val member = when (val selector = expression.selectorExpression) {
      is KtCallExpression -> selector.calleeExpression?.text
      else -> selector?.text
    }
    reportUnlessAllowlisted(expression, "`Json.$member` uses the default instance of kotlinx.serialization.")
  }

  override fun visitSimpleNameExpression(expression: KtSimpleNameExpression) {
    super.visitSimpleNameExpression(expression)

    if (expression !is KtNameReferenceExpression || expression.refersToKotlinxJson().not()) return
    val parent = expression.parent
    if (parent is KtCallableReferenceExpression && parent.callableReference == expression) {
      reportUnlessAllowlisted(parent, "`${parent.text}` references the builder of kotlinx.serialization, whose calls the rule cannot see.")
      return
    }
    val passedAsValue = when (parent) {
      is KtCallExpression, is KtDotQualifiedExpression, is KtUserType, is KtClassLiteralExpression -> false
      else -> true
    }
    if (passedAsValue.not()) return

    reportUnlessAllowlisted(expression, "`Json` passes the default instance of kotlinx.serialization.")
  }

  private fun reportUnlessAllowlisted(element: KtElement, problem: String, fix: String = UseJsonFormat) {
    if (element.insideAllowlisted(ownFormatDeclarations)) return

    report(Finding(Entity.from(element), "$problem $fix"))
  }

  private fun KtNameReferenceExpression.refersToKotlinxJson(): Boolean = refersTo(JsonPackage, JsonName)

  private fun KtExpression.isJsonFormatProperty(): Boolean = jsonFormatProperty() in JsonFormatPropertyNames

  companion object {
    private const val JsonName: String = "Json"
    private const val JsonPackage: String = "kotlinx.serialization.json"
    private const val JsonFqName: String = "$JsonPackage.$JsonName"
    private const val BuilderParameter: String = "builderAction"

    private val UseJsonFormat: String = "Use a constant of `$JsonFormatName` from `$SerializersPackage` " +
      "(${JsonFormatPropertyNames.joinToString { "`$it`" }}); a foreign format uses `$JsonFormatName.$ForeignPropertyName` " +
      "under `@ForeignFormat(sender = \"…\")`."

    /** The fields a format derived from a `JsonFormat` constant may set without `@ForeignFormat`. */
    private val DerivableFields: List<String> = listOf("serializersModule", "classDiscriminator")
  }
}
