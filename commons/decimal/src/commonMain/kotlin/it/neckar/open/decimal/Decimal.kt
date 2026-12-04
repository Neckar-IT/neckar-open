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

import it.neckar.open.unit.number.MayBeNegative
import it.neckar.open.unit.number.PositiveOrZero
import kotlinx.serialization.Serializable

/**
 * An exact decimal number `unscaled × 10^-scale`: `Decimal("9.975")` is unscaled 9975, scale 3.
 *
 * The significand is a [Long] and the scale lies in `0..18`; a result beyond either throws [ArithmeticException].
 * [equals] compares the value, so `Decimal("19.0") == Decimal("19")`. JSON writes the number `9.975`, BSON a `Decimal128`.
 */
@Serializable(with = DecimalSerializer::class)
class Decimal private constructor(
  /** 9975 for `9.975`; never Long.MIN_VALUE. */
  @MayBeNegative
  val unscaled: Long,
  /** Number of digits after the point, `0..MaxScale`: 3 for `9.975`, 0 for `19`. */
  @PositiveOrZero
  val scale: Int,
) : Comparable<Decimal> {

  /** -1, 0 or 1. */
  fun signum(): Int = unscaled.compareTo(0L)

  operator fun unaryMinus(): Decimal = Decimal(-unscaled, scale)

  operator fun plus(other: Decimal): Decimal {
    val scale = maxOf(this.scale, other.scale)
    return create(addExact(unscaledAt(scale), other.unscaledAt(scale)), scale)
  }

  operator fun minus(other: Decimal): Decimal = this + -other

  /** The exact product; its scale is the sum of both scales. */
  operator fun times(other: Decimal): Decimal {
    return create(multiplyExact(unscaled, other.unscaled), scale + other.scale)
  }

  /** `this / other` rounded to [scale] with [rounding]; a quotient such as 1/3 has no exact decimal. */
  fun div(other: Decimal, scale: Int, rounding: RoundingStrategy): Decimal {
    if (other.unscaled == 0L) throw ArithmeticException("Division by zero: $this / $other")
    checkScale(scale)
    // this / other × 10^scale = unscaled × 10^shift / other.unscaled
    val shift = scale - this.scale + other.scale
    val quotient = if (shift >= 0) {
      roundedQuotient(multiplyExact(unscaled, pow10(shift)), other.unscaled, rounding)
    } else {
      roundedQuotient(unscaled, multiplyExact(other.unscaled, pow10(-shift)), rounding)
    }
    return create(quotient, scale)
  }

  /** This value with [newScale] digits after the point; throws when a dropped digit is not zero. */
  fun setScale(newScale: Int): Decimal {
    checkScale(newScale)
    if (newScale >= scale) return create(unscaledAt(newScale), newScale)
    val divisor = pow10(scale - newScale)
    if (unscaled % divisor != 0L) throw ArithmeticException("$this has more than $newScale digits after the point")
    return create(unscaled / divisor, newScale)
  }

  /** This value with [newScale] digits after the point, rounded with [rounding]. */
  fun setScale(newScale: Int, rounding: RoundingStrategy): Decimal {
    checkScale(newScale)
    if (newScale >= scale) return create(unscaledAt(newScale), newScale)
    return create(rounding.roundQuotient(unscaled, pow10(scale - newScale)), newScale)
  }

  /** The same value with the fewest digits after the point: `19.00` → `19`. */
  fun stripTrailingZeros(): Decimal {
    var unscaled = unscaled
    var scale = scale
    while (scale > 0 && unscaled % 10L == 0L) {
      unscaled /= 10L
      scale--
    }
    return Decimal(unscaled, scale)
  }

  /** The value as a [Long]; throws when a digit after the point is not zero. */
  fun toLongExact(): Long = setScale(0).unscaled

  /** The nearest [Double]. */
  fun toDouble(): Double = toString().toDouble()

  /** Compares integer part and fraction separately, so no alignment to a common scale can overflow. */
  override fun compareTo(other: Decimal): Int {
    if (signum() != other.signum()) return signum().compareTo(other.signum())
    val integerPart = unscaled / pow10(scale)
    val otherIntegerPart = other.unscaled / pow10(other.scale)
    if (integerPart != otherIntegerPart) return integerPart.compareTo(otherIntegerPart)
    val scale = maxOf(this.scale, other.scale)
    // A fraction stays below 10^scale ≤ 10^18 after the alignment.
    val fraction = unscaled % pow10(this.scale) * pow10(scale - this.scale)
    val otherFraction = other.unscaled % pow10(other.scale) * pow10(scale - other.scale)
    return fraction.compareTo(otherFraction)
  }

  override fun equals(other: Any?): Boolean = other is Decimal && compareTo(other) == 0

  override fun hashCode(): Int {
    val stripped = stripTrailingZeros()
    return 31 * stripped.unscaled.hashCode() + stripped.scale
  }

  /** Plain notation with [scale] digits after the point: `"-0.050"`, `"19"`. */
  override fun toString(): String {
    val digits = (if (unscaled < 0L) -unscaled else unscaled).toString().padStart(scale + 1, '0')
    val sign = if (unscaled < 0L) "-" else ""
    if (scale == 0) return sign + digits
    return sign + digits.substring(0, digits.length - scale) + "." + digits.substring(digits.length - scale)
  }

  /** [unscaled] at a larger or equal [scale]. */
  private fun unscaledAt(scale: Int): Long = multiplyExact(unscaled, pow10(scale - this.scale))

  companion object {
    /** 10^18 is the largest power of ten in a [Long]. */
    const val MaxScale: Int = 18

    private val Pattern: Regex = Regex("-?[0-9]+(\\.[0-9]+)?")

    private val PowersOfTen: LongArray = LongArray(MaxScale + 1).also { powers ->
      powers[0] = 1L
      for (exponent in 1..MaxScale) powers[exponent] = powers[exponent - 1] * 10L
    }

    /** Parses `"-12.50"`: an optional minus, digits, optionally a point and digits. */
    operator fun invoke(text: String): Decimal = parse(text)

    /** Parses `"-12.50"`: an optional minus, digits, optionally a point and digits. */
    fun parse(text: String): Decimal {
      if (Pattern.matches(text).not()) throw NumberFormatException("<$text> is no decimal number")
      val point = text.indexOf('.')
      val scale = if (point < 0) 0 else text.length - point - 1
      if (scale > MaxScale) throw NumberFormatException("<$text> has more than $MaxScale digits after the point")
      val unscaled = text.replace(".", "").toLongOrNull() ?: throw NumberFormatException("<$text> exceeds the range of a Long")
      if (unscaled == Long.MIN_VALUE) throw NumberFormatException("<$text> exceeds the range of a Long")
      return Decimal(unscaled, scale)
    }

    /** `of(1250, 2)` is `12.50`. */
    fun of(@MayBeNegative unscaled: Long, @PositiveOrZero scale: Int = 0): Decimal {
      require(scale in 0..MaxScale) { "Scale $scale is outside 0..$MaxScale" }
      require(unscaled != Long.MIN_VALUE) { "Long.MIN_VALUE has no negation" }
      return Decimal(unscaled, scale)
    }

    private fun create(unscaled: Long, scale: Int): Decimal {
      checkScale(scale)
      return Decimal(unscaled, scale)
    }

    private fun checkScale(scale: Int) {
      if (scale !in 0..MaxScale) throw ArithmeticException("Scale $scale is outside 0..$MaxScale")
    }

    private fun pow10(exponent: Int): Long {
      if (exponent > MaxScale) throw ArithmeticException("10^$exponent exceeds the range of a Long")
      return PowersOfTen[exponent]
    }

    private fun addExact(a: Long, b: Long): Long {
      val sum = a + b
      // Overflow flips the sign against both operands.
      if ((a xor sum) and (b xor sum) < 0L || sum == Long.MIN_VALUE) throw ArithmeticException("Overflow: $a + $b")
      return sum
    }

    /** Long.MIN_VALUE counts as overflow in [addExact] and [multiplyExact], so every negation and absolute value stays exact. */
    private fun multiplyExact(a: Long, b: Long): Long {
      val product = a * b
      if ((a != 0L && product / a != b) || product == Long.MIN_VALUE) throw ArithmeticException("Overflow: $a * $b")
      return product
    }

    /** Moves the sign of [denominator] to [numerator], as [RoundingStrategy.roundQuotient] takes a positive one; both are above Long.MIN_VALUE. */
    private fun roundedQuotient(numerator: Long, denominator: Long, rounding: RoundingStrategy): Long {
      return if (denominator < 0L) rounding.roundQuotient(-numerator, -denominator) else rounding.roundQuotient(numerator, denominator)
    }
  }
}
