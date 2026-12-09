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
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail

/**
 * Compares every operation with `java.math.BigDecimal` on random values: a result inside the range of [Decimal] must
 * match character by character, any other result must throw [ArithmeticException].
 */
class DifferentialTest {
  private val seed: Long = 20_260_704L

  private fun forEachCase(block: (random: Random) -> Unit) {
    val random = Random(seed)
    repeat(20_000) { caseIndex ->
      try {
        block(random)
      } catch (exception: AssertionError) {
        fail("Case $caseIndex with seed $seed: ${exception.message}", exception)
      }
    }
  }

  /** Magnitudes from 1 to 19 digits, so sums and products reach the limit of a Long. */
  private fun randomDecimal(random: Random): Decimal {
    val digits = random.nextInt(1, 20)
    val bound = if (digits == 19) Long.MAX_VALUE else BigInteger.TEN.pow(digits).toLong()
    return Decimal.of(random.nextLong(-bound + 1, bound), Precision.ofDigitsAfterPoint(random.nextInt(0, Precision.Max.digitsAfterPoint + 1)))
  }

  private fun BigInteger.fitsDecimal(): Boolean = bitLength() < 64 && this != BigInteger.valueOf(Long.MIN_VALUE)

  private fun BigDecimal.fitsDecimal(): Boolean = scale() in 0..Precision.Max.digitsAfterPoint && unscaledValue().fitsDecimal()

  private fun assertMatches(expected: BigDecimal, fitsIntermediate: Boolean, description: String, actual: () -> Decimal) {
    if (fitsIntermediate && expected.fitsDecimal()) {
      assertEquals(expected.toPlainString(), actual().toString(), description)
    } else {
      assertFailsWith<ArithmeticException>(description) { actual() }
    }
  }

  private fun RoundingStrategy.toJava(): java.math.RoundingMode = when (this) {
    RoundingStrategy.HalfAwayFromZero -> java.math.RoundingMode.HALF_UP
    RoundingStrategy.HalfToEven -> java.math.RoundingMode.HALF_EVEN
  }

  private fun BigInteger.timesPowerOfTen(exponent: Int): BigInteger = multiply(BigInteger.TEN.pow(exponent))

  @Test
  fun `text and ordering match`() = forEachCase { random ->
    val a = randomDecimal(random)
    // Every fifth case compares a value with itself at one more digit after the point.
    val b = if (random.nextInt(5) == 0) runCatching { a.toPrecision(Precision.ofDigitsAfterPoint(a.precision.digitsAfterPoint + 1)) }.getOrElse { a } else randomDecimal(random)
    assertEquals(a.toJavaBigDecimal().toPlainString(), a.toString())
    assertEquals(a, Decimal(a.toString()))
    val expected = a.toJavaBigDecimal().compareTo(b.toJavaBigDecimal())
    assertEquals(expected, a.compareTo(b).coerceIn(-1, 1), "$a <=> $b")
    assertEquals(expected == 0, a == b, "$a == $b")
    if (expected == 0) assertEquals(a.hashCode(), b.hashCode(), "hash $a, $b")
  }

  @Test
  fun `arithmetic matches`() = forEachCase { random ->
    val a = randomDecimal(random)
    val b = randomDecimal(random)
    val digits = maxOf(a.precision.digitsAfterPoint, b.precision.digitsAfterPoint)
    val aligned = BigInteger.valueOf(a.unscaled).timesPowerOfTen(digits - a.precision.digitsAfterPoint).fitsDecimal() &&
      BigInteger.valueOf(b.unscaled).timesPowerOfTen(digits - b.precision.digitsAfterPoint).fitsDecimal()
    assertMatches(a.toJavaBigDecimal().add(b.toJavaBigDecimal()), aligned, "$a + $b") { a + b }
    assertMatches(a.toJavaBigDecimal().subtract(b.toJavaBigDecimal()), aligned, "$a - $b") { a - b }
    assertMatches(a.toJavaBigDecimal().multiply(b.toJavaBigDecimal()), true, "$a * $b") { a * b }
  }

  @Test
  fun `division matches`() = forEachCase { random ->
    val a = randomDecimal(random)
    val b = randomDecimal(random)
    if (b.signum() == 0) return@forEachCase
    val digits = random.nextInt(0, Precision.Max.digitsAfterPoint + 1)
    val mode = RoundingStrategy.entries.random(random)
    val shift = digits - a.precision.digitsAfterPoint + b.precision.digitsAfterPoint
    val intermediate = if (shift >= 0) BigInteger.valueOf(a.unscaled).timesPowerOfTen(shift) else BigInteger.valueOf(b.unscaled).timesPowerOfTen(-shift)
    val fitsIntermediate = shift.let { if (it >= 0) it else -it } <= Precision.Max.digitsAfterPoint && intermediate.fitsDecimal()
    val expected = a.toJavaBigDecimal().divide(b.toJavaBigDecimal(), digits, mode.toJava())
    assertMatches(expected, fitsIntermediate, "$a / $b at $digits $mode") { a.div(b, Precision.ofDigitsAfterPoint(digits), mode) }
  }

  @Test
  fun `round matches`() = forEachCase { random ->
    val a = randomDecimal(random)
    val newDigits = random.nextInt(0, Precision.Max.digitsAfterPoint + 1)
    val mode = RoundingStrategy.entries.random(random)
    val expected = a.toJavaBigDecimal().setScale(newDigits, mode.toJava())
    assertMatches(expected, true, "$a round $newDigits $mode") { a.round(Precision.ofDigitsAfterPoint(newDigits), mode) }
  }

}
