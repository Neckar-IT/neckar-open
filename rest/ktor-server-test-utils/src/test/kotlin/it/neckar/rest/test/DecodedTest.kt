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

package it.neckar.rest.test

import assertk.assertThat
import assertk.assertions.isEqualTo
import it.neckar.open.serialization.TrimmedString
import it.neckar.open.serialization.TrimmedStringOrNull
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test

class DecodedTest {

  @Test
  fun `a text arrives trimmed`() {
    assertThat(TextRequest(name = "  Anna ", note = "  hello ").decoded()).isEqualTo(TextRequest(name = "Anna", note = "hello"))
  }

  @Test
  fun `a blank optional text arrives as null`() {
    assertThat(TextRequest(name = "Anna", note = "   ").decoded()).isEqualTo(TextRequest(name = "Anna", note = null))
  }

  @Serializable
  private data class TextRequest(val name: TrimmedString, val note: TrimmedStringOrNull)
}
