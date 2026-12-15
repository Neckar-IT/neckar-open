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
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtNameReferenceExpression

/**
 * Flags `startTransaction`, `commitTransaction` and `abortTransaction`, called or referenced, outside the package
 * `it.neckar.open.mongodb`: `withTransaction` owns its transaction, and a start, commit or abort inside its block breaks the
 * helper's own commit or abort, while the keys recorded before it reach no `ChangeListener`.
 *
 * PSI-based: decides by the name, which no other library of the repository uses.
 */
class TransactionControlOnlyInMongoDbPackage(config: Config) : Rule(
  config,
  description = "A transaction starts, commits and aborts only in the package it.neckar.open.mongodb, whose withTransaction owns it.",
) {

  override fun visitCallExpression(expression: KtCallExpression) {
    super.visitCallExpression(expression)
    reportTransactionControl(expression, (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName())
  }

  override fun visitCallableReferenceExpression(expression: KtCallableReferenceExpression) {
    super.visitCallableReferenceExpression(expression)
    reportTransactionControl(expression, expression.callableReference.getReferencedName())
  }

  private fun reportTransactionControl(element: KtElement, name: String?) {
    if (name !in TransactionControlNames) return
    val packageName = element.containingKtFile.packageFqName.asString()
    if (packageName == OwnerPackage || packageName.startsWith("$OwnerPackage.")) return

    report(
      Finding(
        Entity.from(element),
        "$name belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
      ),
    )
  }

  companion object {
    private const val OwnerPackage: String = "it.neckar.open.mongodb"
    private val TransactionControlNames: Set<String> = setOf("startTransaction", "commitTransaction", "abortTransaction")
  }
}
