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

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.messageContains
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class VatBreakdownTest {
  private val standard: VatTreatment = VatTreatment.StandardRate(VatRate.NineteenPercent)
  private val reduced: VatTreatment = VatTreatment.StandardRate(VatRate.SevenPercent)

  @Test
  fun `taxes each treatment once on its summed net`() {
    val items: List<Pair<VatTreatment, Money.Net>> = listOf(standard to Money.Net(4203), reduced to Money.Net(1000), standard to Money.Net(4203), VatTreatment.ZeroRated to Money.Net(500))

    val breakdowns: List<VatBreakdown> = VatBreakdown.of(items, { it.first }, { it.second })

    // round(84.06 * 0.19) = 15.97, two items taxed one by one would give 15.98
    assertThat(breakdowns.map { it.treatment to it.amounts.vatAmount }).containsExactly(
      VatTreatment.ZeroRated to Money.Vat(0),
      reduced to Money.Vat(70),
      standard to Money.Vat(1597),
    )
  }

  @Test
  fun `joins a rate with a binary error into its treatment`() {
    val items: List<VatTreatment> = listOf(standard, VatTreatment.StandardRate(VatRate(0.19000000000000003)))

    assertThat(VatBreakdown.of(items, { it }, { Money.Net(100) }).map { it.amounts.net }).containsExactly(Money.Net(200))
  }

  @Test
  fun `throws when a sum leaves Long`() {
    assertFailure { VatBreakdown.of(listOf(Long.MAX_VALUE, 1L), { standard }, { Money.Net(it) }) }.isInstanceOf(ArithmeticException::class)
  }

  @Test
  fun `throws when a negative sum leaves Long`() {
    assertFailure { VatBreakdown.of(listOf(Long.MIN_VALUE, -1L), { standard }, { Money.Net(it) }) }.isInstanceOf(ArithmeticException::class)
  }

  @Test
  fun `sums nets of mixed signs whose total fits although a partial sum does not`() {
    val breakdown: List<VatBreakdown> = VatBreakdown.of(listOf(Long.MAX_VALUE, 1L, -Long.MAX_VALUE), { VatTreatment.ZeroRated }, { Money.Net(it) })

    assertThat(breakdown.single().amounts.net).isEqualTo(Money.Net(1))
  }

  @Test
  fun `refuses amounts at a rate other than the treatment`() {
    assertFailure { VatBreakdown(standard, Money.WithVat(Money.Net(100), VatRate.SevenPercent)) }.messageContains("differs from the rate 0.19 of category S")
  }

  @Test
  fun `refuses category S at the rate zero`() {
    assertFailure { VatTreatment.StandardRate(VatRate.Zero) }.messageContains("BR-S-05")
  }

  @Test
  fun `refuses an exemption reason without text and code`() {
    assertFailure { VatExemptionReason() }.messageContains("needs a text or a code")
  }

  @Test
  fun `serializes a treatment with its category code as type`() {
    val treatments: List<VatTreatment> = listOf(standard, VatTreatment.ZeroRated, VatTreatment.ReverseCharge)

    val json: String = Json.encodeToString(treatments)

    assertThat(json).isEqualTo("""[{"type":"S","rate":0.19},{"type":"Z"},{"type":"AE"}]""")
    assertThat(Json.decodeFromString<List<VatTreatment>>(json)).isEqualTo(treatments)
  }
}
