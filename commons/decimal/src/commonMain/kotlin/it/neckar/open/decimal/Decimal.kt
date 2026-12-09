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
import it.neckar.open.unit.number.MayBeNegative
import kotlinx.serialization.Serializable

/**
 * An exact decimal number: `Decimal("9.975")` is 9975 thousandths.
 *
 * The significand is a [Long] and the [precision] lies between [Precision.Whole] and [Precision.Max]; a result beyond either throws [ArithmeticException].
 * [equals] compares the value, so `Decimal("19.0") == Decimal("19")`. JSON writes the number `9.975`, BSON a `Decimal128`.
 */
@Serializable(with = DecimalSerializer::class)
class Decimal private constructor(
  /** 9975 for `9.975`; never Long.MIN_VALUE, so every negation stays exact. */
  @MayBeNegative
  val unscaled: Long,
  /** [Precision.Thousandths] for `9.975`, [Precision.Hundredths] for `19.00`. */
  val precision: Precision,
) : Comparable<Decimal> {
  init {
    require(unscaled != Long.MIN_VALUE) { "Long.MIN_VALUE has no negation" }
  }

  private val digits: Int
    get() = precision.digitsAfterPoint

  /** -1, 0 or 1. */
  fun signum(): Int = unscaled.compareTo(0L)

  operator fun unaryMinus(): Decimal = Decimal(-unscaled, precision)

  operator fun plus(other: Decimal): Decimal {
    val digits = maxOf(this.digits, other.digits)
    return create(addExact(unscaledAt(digits), other.unscaledAt(digits)), digits)
  }

  operator fun minus(other: Decimal): Decimal = this + -other

  /** The exact product; its digits after the point are those of both factors together. */
  operator fun times(other: Decimal): Decimal {
    return create(multiplyExact(unscaled, other.unscaled), digits + other.digits)
  }

  /** `this / other` rounded to [precision] with [rounding]; a quotient such as 1/3 has no exact decimal. */
  fun div(other: Decimal, precision: Precision, rounding: RoundingStrategy): Decimal {
    if (other.unscaled == 0L) throw ArithmeticException("Division by zero: $this / $other")
    val digits = precision.digitsAfterPoint
    // this / other × 10^digits = unscaled × 10^shift / other.unscaled
    val shift = digits - this.digits + other.digits
    val quotient = if (shift >= 0) {
      roundedQuotient(multiplyExact(unscaled, pow10(shift)), other.unscaled, rounding)
    } else {
      roundedQuotient(unscaled, multiplyExact(other.unscaled, pow10(-shift)), rounding)
    }
    return create(quotient, digits)
  }

  /** This value at [precision]: `12.5` at [Precision.Thousandths] is `12.500`; throws when a dropped digit is not zero. */
  fun toPrecision(precision: Precision): Decimal {
    val newDigits = precision.digitsAfterPoint
    if (newDigits >= digits) return create(unscaledAt(newDigits), newDigits)
    val divisor = pow10(digits - newDigits)
    if (unscaled % divisor != 0L) throw ArithmeticException("$this has more than $newDigits digits after the point")
    return create(unscaled / divisor, newDigits)
  }

  /** This value rounded to [precision] with [rounding]. */
  fun round(precision: Precision, rounding: RoundingStrategy): Decimal {
    val newDigits = precision.digitsAfterPoint
    if (newDigits >= digits) return create(unscaledAt(newDigits), newDigits)
    return create(rounding.roundQuotient(unscaled, pow10(digits - newDigits)), newDigits)
  }

  /** The same value with the fewest digits after the point: `19.00` → `19`. */
  fun stripTrailingZeros(): Decimal {
    var unscaled = unscaled
    var digits = digits
    while (digits > 0 && unscaled % 10L == 0L) {
      unscaled /= 10L
      digits--
    }
    return create(unscaled, digits)
  }

  /** The value as a [Long]; throws when a digit after the point is not zero. */
  fun toLongExact(): Long = toPrecision(Precision.Whole).unscaled

  /** The nearest [Double]. */
  fun toDouble(): Double = toString().toDouble()

  /** Compares integer part and fraction separately, so no alignment to common digits can overflow. */
  override fun compareTo(other: Decimal): Int {
    if (signum() != other.signum()) return signum().compareTo(other.signum())
    val integerPart = unscaled / pow10(digits)
    val otherIntegerPart = other.unscaled / pow10(other.digits)
    if (integerPart != otherIntegerPart) return integerPart.compareTo(otherIntegerPart)
    val digits = maxOf(this.digits, other.digits)
    // A fraction stays below 10^digits ≤ 10^18 after the alignment.
    val fraction = unscaled % pow10(this.digits) * pow10(digits - this.digits)
    val otherFraction = other.unscaled % pow10(other.digits) * pow10(digits - other.digits)
    return fraction.compareTo(otherFraction)
  }

  override fun equals(other: Any?): Boolean = other is Decimal && compareTo(other) == 0

  override fun hashCode(): Int {
    val stripped = stripTrailingZeros()
    return 31 * stripped.unscaled.hashCode() + stripped.digits
  }

  /** Plain notation with the digits of [precision]: `"-0.050"`, `"19"`. */
  override fun toString(): String {
    val figures = (if (unscaled < 0L) -unscaled else unscaled).toString().padStart(digits + 1, '0')
    val sign = if (unscaled < 0L) "-" else ""
    if (digits == 0) return sign + figures
    return sign + figures.substring(0, figures.length - digits) + "." + figures.substring(figures.length - digits)
  }

  /** [unscaled] at a larger or equal number of [digits] after the point. */
  private fun unscaledAt(digits: Int): Long = multiplyExact(unscaled, pow10(digits - this.digits))

  companion object {
    private val MaxDigits: Int = Precision.Max.digitsAfterPoint

    private val Pattern: Regex = Regex("-?[0-9]+(\\.[0-9]+)?")

    private val PowersOfTen: LongArray = LongArray(MaxDigits + 1).also { powers ->
      powers[0] = 1L
      for (exponent in 1..MaxDigits) powers[exponent] = powers[exponent - 1] * 10L
    }

    /** Parses `"-12.50"`: an optional minus, digits, optionally a point and digits. */
    operator fun invoke(text: String): Decimal = parse(text)

    /** Parses `"-12.50"`: an optional minus, digits, optionally a point and digits. */
    fun parse(text: String): Decimal {
      if (Pattern.matches(text).not()) throw NumberFormatException("<$text> is no decimal number")
      val point = text.indexOf('.')
      val digits = if (point < 0) 0 else text.length - point - 1
      if (digits > MaxDigits) throw NumberFormatException("<$text> has more than $MaxDigits digits after the point")
      val unscaled = text.replace(".", "").toLongOrNull() ?: throw NumberFormatException("<$text> exceeds the range of a Long")
      if (unscaled == Long.MIN_VALUE) throw NumberFormatException("<$text> exceeds the range of a Long")
      return create(unscaled, digits)
    }

    /** `of(1250, Precision.Hundredths)` is `12.50`. */
    fun of(@MayBeNegative unscaled: Long, precision: Precision = Precision.Whole): Decimal {
      return Decimal(unscaled, precision)
    }

    /** Throws [ArithmeticException] for a result with more digits after the point than [Precision.Max]. */
    private fun create(unscaled: Long, digits: Int): Decimal {
      if (digits !in 0..MaxDigits) throw ArithmeticException("$digits digits after the point are outside 0..$MaxDigits")
      return Decimal(unscaled, Precision.ofDigitsAfterPoint(digits))
    }

    private fun pow10(exponent: Int): Long {
      if (exponent > MaxDigits) throw ArithmeticException("10^$exponent exceeds the range of a Long")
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
