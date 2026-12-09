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
package it.neckar.open.kotlin.lang

import kotlin.jvm.JvmInline

/**
 * The smallest step after the point a decimal number holds: [Hundredths] is 0.01, [Whole] is 1.
 * A step above 1, such as thousands, is a statement about an amount and no precision of a decimal number.
 */
@JvmInline
value class Precision private constructor(
  /** 2 for [Hundredths], 0 for [Whole]. */
  val digitsAfterPoint: Int,
) {
  init {
    require(digitsAfterPoint in 0..MaxDigitsAfterPoint) { "$digitsAfterPoint digits after the point are outside 0..$MaxDigitsAfterPoint" }
  }

  companion object {
    /** 10^18 is the largest power of ten in a [Long]. */
    internal const val MaxDigitsAfterPoint: Int = 18

    val Whole: Precision = Precision(0)
    val Tenths: Precision = Precision(1)
    val Hundredths: Precision = Precision(2)
    val Thousandths: Precision = Precision(3)
    val TenThousandths: Precision = Precision(4)
    val HundredThousandths: Precision = Precision(5)
    val Millionths: Precision = Precision(6)
    val Max: Precision = Precision(MaxDigitsAfterPoint)

    /** For a step without a constant: `ofDigitsAfterPoint(9)` is 10^-9. */
    fun ofDigitsAfterPoint(digitsAfterPoint: Int): Precision {
      return Precision(digitsAfterPoint)
    }
  }
}
