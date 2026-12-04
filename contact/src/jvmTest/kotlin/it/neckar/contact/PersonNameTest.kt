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
package it.neckar.contact

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import org.junit.jupiter.api.Test

class PersonNameTest {

  @Test
  fun `the last word is the last name and the words before it the first name`() {
    assertThat(PersonName.parse("Johann Wolfgang von Goethe")).isEqualTo(PersonName(firstName = "Johann Wolfgang von", lastName = "Goethe"))
  }

  @Test
  fun `splits at a no-break space`() {
    assertThat(PersonName.parse("Hermann\u00A0Hesse")).isEqualTo(PersonName(firstName = "Hermann", lastName = "Hesse"))
  }

  @Test
  fun `splits at a narrow no-break space and drops a no-break space at either end`() {
    assertThat(PersonName.parse("\u00A0Alice\u202FMüller\u00A0")).isEqualTo(PersonName(firstName = "Alice", lastName = "Müller"))
  }

  @Test
  fun `a single word is the last name`() {
    assertThat(PersonName.parse("Hesse")).isEqualTo(PersonName(firstName = null, lastName = "Hesse"))
  }

  @Test
  fun `drops whitespace at either end and collapses runs of whitespace`() {
    assertThat(PersonName.parse("  Anna \t Maria  Müller ")).isEqualTo(PersonName(firstName = "Anna Maria", lastName = "Müller"))
  }

  @Test
  fun `a name of whitespace only fails`() {
    assertFailure { PersonName.parse("   ") }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `a blank last name or a blank first name fails`() {
    assertFailure { PersonName(firstName = null, lastName = " ") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { PersonName(firstName = " ", lastName = "Hesse") }.isInstanceOf<IllegalArgumentException>()
  }
}
