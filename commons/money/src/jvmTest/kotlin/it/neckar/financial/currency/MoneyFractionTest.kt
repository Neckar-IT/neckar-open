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

import assertk.*
import assertk.assertions.*
import it.neckar.open.decimal.Decimal
import it.neckar.open.i18n.I18nConfiguration
import it.neckar.open.kotlin.lang.WhitespaceConfig
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.serialization.roundTrip
import org.junit.jupiter.api.Test

class MoneyFractionTest {
  @Test
  fun `every factory states the same cents`() {
    val expected = MoneyFraction.cents(Decimal("100"))
    assertThat(MoneyFraction.cents(100)).isEqualTo(expected)
    assertThat(MoneyFraction.cents(100L)).isEqualTo(expected)
    assertThat(MoneyFraction.cents(100.0)).isEqualTo(expected)
    assertThat(MoneyFraction.euros(1.0)).isEqualTo(expected)
    assertThat(100.cents100).isEqualTo(expected)
    assertThat(1.euro100).isEqualTo(expected)
    assertThat(MoneyFraction.cents(Decimal("100.00"))).isEqualTo(expected)
  }

  @Test
  fun `a price finer than a centi-cent stays exact`() {
    assertThat(MoneyFraction.cents(0.941).exactCents.toString()).isEqualTo("0.941")
    assertThat(MoneyFraction.euros(0.3245).exactCents.toString()).isEqualTo("32.45")
    assertThat(MoneyFraction.cents(0.1234567).exactCents.toString()).isEqualTo("0.123457")
  }

  @Test
  fun `a factor rounds the noise of the double product away`() {
    assertThat(119.5 * 1.19).isEqualTo(142.20499999999998)
    assertThat(MoneyFraction.euros(119.50).timesAndRound(1.19)).isEqualTo(MoneyFraction.cents(Decimal("14220.5")))
    assertThat(MoneyFraction.euros(119.50).timesAndRound(0.19)).isEqualTo(MoneyFraction.cents(Decimal("2270.5")))
    assertThat(MoneyFraction.cents(100).divAndRound(3.0)).isEqualTo(MoneyFraction.cents(Decimal("33.333333")))
  }

  @Test
  fun `rounding to cents moves a half away from zero`() {
    assertThat(MoneyFraction.cents(Decimal("-2.5")).roundToCents()).isEqualTo(Money(-3))
    assertThat(MoneyFraction.cents(Decimal("2.5")).roundToCents()).isEqualTo(Money(3))
    assertThat(MoneyFraction.cents(0.941).roundToCents()).isEqualTo(Money(1))
  }

  @Test
  fun testMultiplicationWithRounding() {
    assertThat((MoneyFraction.euros(21.13).timesAndRound(1.19)).toString()).isEqualTo("2,514.47 ct")
    assertThat((MoneyFraction.euros(21.13).timesAndRound(1.19)).formatAsEuros(whitespaceConfig = WhitespaceConfig.Spaces)).isEqualTo("25.14 €")
    assertThat((MoneyFraction.euros(21.14).timesAndRound(0.19)).toString()).isEqualTo("401.66 ct")
    assertThat((MoneyFraction.euros(21.14).timesAndRound(0.19)).formatAsEuros(whitespaceConfig = WhitespaceConfig.Spaces)).isEqualTo("4.02 €")
    assertThat((MoneyFraction.euros(119.50).timesAndRound(1.19)).formatAsEuros(whitespaceConfig = WhitespaceConfig.Spaces)).isEqualTo("142.21 €")
  }

  @Test
  fun testFormat() {
    assertThat(MoneyFraction.cents(173).formatAsCents(I18nConfiguration.Germany, WhitespaceConfig.Spaces)).isEqualTo("173,00 ct")
    assertThat(MoneyFraction.cents(173).formatAsEuros(I18nConfiguration.Germany, WhitespaceConfig.Spaces)).isEqualTo("1,73 €")
    assertThat(MoneyFraction.cents(173).formatAsCents(I18nConfiguration.US, WhitespaceConfig.Spaces)).isEqualTo("173.00 ct")
    assertThat(MoneyFraction.cents(173).formatAsEuros(I18nConfiguration.US, WhitespaceConfig.Spaces)).isEqualTo("1.73 €")
    assertThat(MoneyFraction.Zero.formatOrIfZero("-")).isEqualTo("-")
  }

  @Test
  fun `JSON holds the exact cents`() {
    roundTrip(MoneyFraction.cents(179), encoder = JsonFormat.WithDefaultsPretty) {
      //language=JSON
      """
        179
      """.trimIndent()
    }
    roundTrip(MoneyFraction.cents(0.941), encoder = JsonFormat.WithDefaultsPretty) {
      //language=JSON
      """
        0.941
      """.trimIndent()
    }
  }

  @Test
  fun `arithmetic is exact`() {
    val sum = MoneyFraction.cents(Decimal("0.1")) + MoneyFraction.cents(Decimal("0.2"))
    assertThat(sum).isEqualTo(MoneyFraction.cents(Decimal("0.3")))
    assertThat(MoneyFraction.cents(100) - MoneyFraction.cents(200)).isEqualTo(MoneyFraction.cents(-100))
    assertThat(MoneyFraction.cents(Decimal("0.941")) * 3).isEqualTo(MoneyFraction.cents(Decimal("2.823")))
    assertThat(-MoneyFraction.cents(5)).isEqualTo(MoneyFraction.cents(-5))
    assertThat(MoneyFraction.cents(100) / MoneyFraction.cents(400)).isEqualTo(0.25)
    assertThat(listOf(MoneyFraction.cents(179), MoneyFraction.cents(0.5)).sum()).isEqualTo(MoneyFraction.cents(Decimal("179.5")))
    assertThat(MoneyFraction.fastSumBy(listOf(1, 2)) { MoneyFraction.cents(it) }).isEqualTo(MoneyFraction.cents(3))
  }

  @Test
  fun `times fails on overflow`() {
    assertFailure { MoneyFraction.cents(Long.MAX_VALUE / 2) * 3 }.isInstanceOf(ArithmeticException::class)
  }
}
