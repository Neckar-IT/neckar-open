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
package it.neckar.open.decimal

import it.neckar.open.kotlin.lang.Precision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DecimalGoldenTest {
  @Test
  fun `text is read and written in plain notation with its precision`() {
    val cases = listOf(
      "0" to "0",
      "-0" to "0",
      "0.00" to "0.00",
      "-1" to "-1",
      "12.50" to "12.50",
      "007.5" to "7.5",
      "9.975" to "9.975",
      "-0.050" to "-0.050",
      "0.000000000000000001" to "0.000000000000000001",
      "9223372036854775807" to "9223372036854775807",
      "-922337203.6854775807" to "-922337203.6854775807",
    )
    for ((input, expected) in cases) {
      assertEquals(expected, Decimal(input).toString(), input)
    }
  }

  @Test
  fun `text outside the grammar or the range is rejected`() {
    val rejected = listOf(
      "", " 1", "1 ", "+1", "-", ".5", "1.", "1..2", "1,5", "1e5", "1E+5", "NaN", "Infinity",
      "9223372036854775808", "-9223372036854775808", "0.0000000000000000001",
    )
    for (text in rejected) {
      assertFailsWith<NumberFormatException>(text) { Decimal(text) }
    }
  }

  @Test
  fun `equality compares the value`() {
    assertEquals(Decimal("19"), Decimal("19.00"))
    assertEquals(Decimal("19").hashCode(), Decimal("19.00").hashCode())
    assertEquals(Decimal("0"), Decimal("-0.000"))
    assertNotEquals(Decimal("2.5"), Decimal("2.51"))
    assertNotEquals(Decimal("600"), Decimal("6"))
  }

  @Test
  fun `ordering holds across signs and integer parts and fractions`() {
    val sorted = listOf("-11", "-2", "-1.5", "-1.05", "-0.01", "0", "0.001", "0.9", "1", "1.09", "1.1", "9.975", "10", "922337203685477580.7")
      .map(Decimal::parse)
    for (i in sorted.indices) {
      for (j in sorted.indices) {
        assertEquals(i.compareTo(j), sorted[i].compareTo(sorted[j]), "${sorted[i]} vs ${sorted[j]}")
      }
    }
  }

  @Test
  fun `arithmetic is exact with the precision rules of java math BigDecimal`() {
    assertEquals("3.55", (Decimal("1.25") + Decimal("2.30")).toString())
    assertEquals("-1.05", (Decimal("1.25") - Decimal("2.30")).toString())
    assertEquals("0.00", (Decimal("1.25") - Decimal("1.25")).toString())
    assertEquals("-2.5", (-Decimal("2.5")).toString())
    assertEquals("997.50000", (Decimal("100.00") * Decimal("9.975")).toString())
    assertEquals("-7.50", (Decimal("-2.5") * Decimal("3.0")).toString())
  }

  @Test
  fun `a result beyond the range throws`() {
    val max = Decimal("9223372036854775807")
    assertFailsWith<ArithmeticException> { max + Decimal("1") }
    assertFailsWith<ArithmeticException> { -max - Decimal("1") }
    assertFailsWith<ArithmeticException> { max * Decimal("2") }
    assertFailsWith<ArithmeticException> { Decimal("1.5") + Decimal("92233720368547758.07") }
    assertFailsWith<ArithmeticException> { Decimal("0.000000001") * Decimal("0.0000000001") }
  }

  @Test
  fun `division rounds to the requested precision`() {
    assertEquals("0.33333", Decimal("1").div(Decimal("3"), Precision.HundredThousandths, RoundingStrategy.HalfAwayFromZero).toString())
    assertEquals("-0.66667", Decimal("-2").div(Decimal("3"), Precision.HundredThousandths, RoundingStrategy.HalfAwayFromZero).toString())
    assertEquals("-0.66667", Decimal("2").div(Decimal("-3"), Precision.HundredThousandths, RoundingStrategy.HalfAwayFromZero).toString())
    assertEquals("0.12", Decimal("0.25").div(Decimal("2"), Precision.Hundredths, RoundingStrategy.HalfToEven).toString())
    assertEquals("0.00", Decimal("0").div(Decimal("3"), Precision.Hundredths, RoundingStrategy.HalfAwayFromZero).toString())
    assertFailsWith<ArithmeticException> { Decimal("1").div(Decimal("0.0"), Precision.Hundredths, RoundingStrategy.HalfAwayFromZero) }
  }

  @Test
  fun `round rounds a half by the strategy and toPrecision throws on a dropped digit`() {
    // input to HalfAwayFromZero, HalfToEven at Precision.Whole
    val table = listOf(
      "5.5" to listOf("6", "6"),
      "2.5" to listOf("3", "2"),
      "1.6" to listOf("2", "2"),
      "1.1" to listOf("1", "1"),
      "-1.1" to listOf("-1", "-1"),
      "-1.6" to listOf("-2", "-2"),
      "-2.5" to listOf("-3", "-2"),
      "-5.5" to listOf("-6", "-6"),
    )
    for ((input, expected) in table) {
      for ((rounding, want) in RoundingStrategy.entries.zip(expected)) {
        assertEquals(want, Decimal(input).round(Precision.Whole, rounding).toString(), "$input round(Whole, $rounding)")
      }
      assertFailsWith<ArithmeticException>(input) { Decimal(input).toPrecision(Precision.Whole) }
    }
    assertEquals("12.500", Decimal("12.5").toPrecision(Precision.Thousandths).toString())
    assertEquals("1", Decimal("1.0").toPrecision(Precision.Whole).toString())
    assertEquals("1.00", Decimal("0.999").round(Precision.Hundredths, RoundingStrategy.HalfAwayFromZero).toString())
  }

  @Test
  fun `values convert to text and Long and Double`() {
    assertEquals("19", Decimal("19.00").stripTrailingZeros().toString())
    assertEquals("600", Decimal("600.0").stripTrailingZeros().toString())
    assertEquals(12L, Decimal("12.00").toLongExact())
    assertFailsWith<ArithmeticException> { Decimal("12.5").toLongExact() }
    assertEquals(9.975, Decimal("9.975").toDouble())
    assertEquals("12.50", Decimal.of(1250, Precision.Hundredths).toString())
    assertEquals(Precision.Thousandths, Decimal("9.975").precision)
    assertFailsWith<IllegalArgumentException> { Precision.ofDigitsAfterPoint(19) }
    assertFailsWith<IllegalArgumentException> { Decimal.of(Long.MIN_VALUE) }
  }

}
