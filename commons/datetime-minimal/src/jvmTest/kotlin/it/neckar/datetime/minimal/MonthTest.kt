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
package it.neckar.datetime.minimal

import assertk.*
import assertk.assertions.*
import org.junit.jupiter.api.Test

class MonthTest {
  @Test
  fun `a month outside 1 to 12 is rejected`() {
    listOf(0, 13, -1).forEach { month ->
      assertFailure { Month(month) }.isInstanceOf<IllegalArgumentException>()
    }
  }

  @Test
  fun `days before this month count the leap day from March on`() {
    assertThat(Month.January.daysBeforeThisMonth(Year(2024))).isEqualTo(0)
    assertThat(Month.February.daysBeforeThisMonth(Year(2023))).isEqualTo(31)
    assertThat(Month.March.daysBeforeThisMonth(Year(2023))).isEqualTo(59)
    assertThat(Month.March.daysBeforeThisMonth(Year(2024))).isEqualTo(60)
  }
}
