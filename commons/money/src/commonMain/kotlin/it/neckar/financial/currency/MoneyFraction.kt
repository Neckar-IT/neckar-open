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

import it.neckar.financial.currency.io.MoneyFractionAsCentsSerializer
import it.neckar.open.annotations.CrossLayer
import it.neckar.open.decimal.Decimal
import it.neckar.open.decimal.RoundingStrategy
import it.neckar.open.formatting.formatCents
import it.neckar.open.formatting.formatEuro
import it.neckar.open.i18n.CurrentI18nConfiguration
import it.neckar.open.i18n.I18nConfiguration
import it.neckar.open.kotlin.lang.Precision
import it.neckar.open.kotlin.lang.WhitespaceConfig
import it.neckar.open.kotlin.lang.requireFinite
import it.neckar.open.unit.currency.EUR
import it.neckar.open.unit.currency.ct
import it.neckar.open.unit.number.IsFinite
import it.neckar.open.unit.other.pct
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * An amount finer than a cent, such as the price of a kilowatt hour: `0.941` ct. Exact in cents; a [Double] that enters
 * through a factory or a factor rounds to [DoublePrecision] of a cent.
 *
 * Serialized as cents by [MoneyFractionAsCentsSerializer]: JSON `0.941`, BSON the `Decimal128` `0.941`.
 */
@CrossLayer("Money value object — identical shape across Domain, Mongo entity, and REST layers")
@Serializable(with = MoneyFractionAsCentsSerializer::class)
@JvmInline
value class MoneyFraction internal constructor(
  /** `0.941` for 0,941 ct, `179` for 1,79 €. */
  val exactCents: @ct Decimal,
) : Comparable<MoneyFraction> {

  /** For display and comparisons in a check; a calculation takes [exactCents]. */
  val cents: @ct Double
    get() = exactCents.toDouble()

  /** For display; a calculation takes [exactCents]. */
  val euros: @EUR Double
    get() = exactCents.toDouble() / CentsPerEuro

  @Deprecated("Formats as cents - use the method that makes it clear that it formats as cents")
  fun format(i18nConfiguration: I18nConfiguration = CurrentI18nConfiguration, whitespaceConfig: WhitespaceConfig = WhitespaceConfig.NonBreaking): String {
    return formatAsCents(i18nConfiguration, whitespaceConfig)
  }

  fun formatAsCents(i18nConfiguration: I18nConfiguration, whitespaceConfig: WhitespaceConfig): String {
    return cents.formatCents(i18nConfiguration, whitespaceConfig)
  }

  fun formatAsEuros(i18nConfiguration: I18nConfiguration = CurrentI18nConfiguration, whitespaceConfig: WhitespaceConfig = WhitespaceConfig.NonBreaking): String {
    return euros.formatEuro(i18nConfiguration, whitespaceConfig)
  }

  /** [fallbackIfZero] for zero, else [format]. */
  fun formatOrIfZero(fallbackIfZero: String, i18nConfiguration: I18nConfiguration = CurrentI18nConfiguration, whitespaceConfig: WhitespaceConfig = WhitespaceConfig.NonBreaking): String {
    if (isZero()) return fallbackIfZero
    return formatAsCents(i18nConfiguration, whitespaceConfig)
  }

  override operator fun compareTo(other: MoneyFraction): Int {
    return exactCents.compareTo(other.exactCents)
  }

  operator fun minus(other: MoneyFraction): MoneyFraction {
    return MoneyFraction(exactCents - other.exactCents)
  }

  operator fun plus(other: MoneyFraction): MoneyFraction {
    return MoneyFraction(exactCents + other.exactCents)
  }

  operator fun div(other: MoneyFraction): @pct Double {
    require(other.isZero().not()) { "Cannot divide by zero money fraction" }
    return exactCents.toDouble() / other.exactCents.toDouble()
  }

  fun divAndRound(other: Double): MoneyFraction {
    other.requireFinite()
    require(other != 0.0) { "Cannot divide money by zero" }
    return cents(exactCents.toDouble() / other)
  }

  fun timesAndRound(factor: Double): MoneyFraction {
    factor.requireFinite()
    return cents(exactCents.toDouble() * factor)
  }

  operator fun times(factor: Int): MoneyFraction {
    return MoneyFraction(exactCents * Decimal.of(factor.toLong()))
  }

  operator fun unaryMinus(): MoneyFraction {
    return MoneyFraction(-exactCents)
  }

  fun isZero(): Boolean {
    return exactCents.signum() == 0
  }

  fun roundToCents(): Money {
    return Money(exactCents.round(Precision.Whole, RoundingStrategy.Default).toLongExact())
  }

  override fun toString(): String {
    return formatAsCents(I18nConfiguration.US, WhitespaceConfig.Spaces)
  }

  companion object {
    val Zero: MoneyFraction = MoneyFraction(Decimal.of(0L))

    /** The precision a [Double] keeps: a millionth of a cent. */
    val DoublePrecision: Precision = Precision.Millionths

    private const val CentsPerEuro: Int = 100

    fun cents(cents: @ct Decimal): MoneyFraction {
      return MoneyFraction(cents)
    }

    /** Rounds to [DoublePrecision] of a cent: `0.941` stays `0.941`. */
    fun cents(cents: @IsFinite @ct Double): MoneyFraction {
      cents.requireFinite { "Finite value required but was <$cents>" }
      val unscaled = RoundingStrategy.Default.roundToLong(cents * MillionthsPerCent)
      return MoneyFraction(Decimal.of(unscaled, DoublePrecision).stripTrailingZeros())
    }

    fun cents(cents: @ct Int): MoneyFraction {
      return MoneyFraction(Decimal.of(cents.toLong()))
    }

    fun cents(cents: @ct Long): MoneyFraction {
      return MoneyFraction(Decimal.of(cents))
    }

    /** Rounds to [DoublePrecision] of a cent. */
    fun euros(euros: @IsFinite @EUR Double): MoneyFraction {
      euros.requireFinite { "Finite value required but was <$euros>" }
      return cents(euros * CentsPerEuro)
    }

    /** The sum of [callback] over [elements]. */
    inline fun <T> fastSumBy(elements: List<T>, callback: (value: T) -> MoneyFraction): MoneyFraction {
      var sum = Zero
      for (element in elements) sum += callback(element)
      return sum
    }

    /** Steps of [DoublePrecision] in one cent. */
    private const val MillionthsPerCent: Double = 1_000_000.0
  }
}

val @EUR Double.euro100: MoneyFraction
  get() = MoneyFraction.euros(this)

val @EUR Int.euro100: MoneyFraction
  get() = MoneyFraction.euros(this.toDouble())

val @ct Double.cents100: MoneyFraction
  get() = MoneyFraction.cents(this)

val @ct Int.cents100: MoneyFraction
  get() = MoneyFraction.cents(this)

fun Iterable<MoneyFraction>.sum(): MoneyFraction {
  return fold(MoneyFraction.Zero) { sum, element -> sum + element }
}
