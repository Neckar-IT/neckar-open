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
package it.neckar.ktor.jwt.jwks

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class JwkKeyIdTest {
  @Test
  fun `the loggable key id shows a line break as a question mark`() {
    assertThat(JwkKeyId("rotated\nWARN forged line").loggable).isEqualTo("rotated?WARN forged line")
  }

  @Test
  fun `the loggable key id shows unicode line breaks and text direction overrides as question marks`() {
    assertThat(JwkKeyId("a\u0085b\u009Bc\u2028d\u2029e\u202Ef").loggable).isEqualTo("a?b?c?d?e?f")
  }

  @Test
  fun `the loggable key id stops after 64 characters`() {
    assertThat(JwkKeyId("k".repeat(1000)).loggable).isEqualTo("k".repeat(64))
  }

  @Test
  fun `the loggable key id shows half of a character cut at the limit as a question mark`() {
    assertThat(JwkKeyId("k".repeat(63) + "\uD83D\uDE00").loggable).isEqualTo("k".repeat(63) + "?")
  }

  @Test
  fun `the loggable key id of an ordinary key is the key id`() {
    assertThat(JwkKeyId("hK3x-9Qp").loggable).isEqualTo("hK3x-9Qp")
  }
}
