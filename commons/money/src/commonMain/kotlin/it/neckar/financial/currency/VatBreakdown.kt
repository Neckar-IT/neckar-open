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
package it.neckar.financial.currency

import kotlinx.serialization.Serializable

/**
 * The VAT of one category: its taxable amount, the VAT on it and the gross (BG-23 of an e-invoice, a tax line of a quote).
 */
@Serializable
data class VatBreakdown(
  val category: VatCategory,
  val amounts: Money.WithVat,
) {
  init {
    require(amounts.vatRate == category.rate) { "rate ${amounts.vatRate.vat} of the amounts differs from the rate ${category.rate.vat} of category ${category.code}" }
  }

  companion object {
    /**
     * One breakdown per category over the nets of [items], sorted by rate and code; the VAT is computed once on the summed net of a category.
     * Throws [ArithmeticException] when the sum of a category leaves the range of `Long` cents; a partial sum may leave it.
     */
    fun <T> of(items: List<T>, category: (T) -> VatCategory, net: (T) -> Money.Net): List<VatBreakdown> {
      return items.groupBy(category)
        .map { (itemCategory, itemsOfCategory) ->
          val summedNet = Money.Net(itemsOfCategory.sumExactly { net(it).cents })
          VatBreakdown(itemCategory, Money.WithVat(summedNet, itemCategory.rate))
        }
        .sortedWith(compareBy({ it.category.rate.basisPoints }, { it.category.code }))
    }
  }
}
