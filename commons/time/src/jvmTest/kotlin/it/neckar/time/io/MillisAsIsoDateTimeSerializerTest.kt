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
package it.neckar.time.io

import assertk.*
import assertk.assertions.*
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.time.Millis
import org.junit.jupiter.api.Test

class MillisAsIsoDateTimeSerializerTest {
  @Test
  fun testNonFinite() {
    listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { value ->
      assertFailure { JsonFormat.Wire.encodeToString(MillisAsIsoDateTimeSerializer, Millis(value)) }
        .messageContains("as ISO date time")
    }
  }

  @Test
  fun testFinite() {
    assertThat(JsonFormat.Wire.encodeToString(MillisAsIsoDateTimeSerializer, Millis(631351531531.0))).isEqualTo("\"1990-01-03T07:25:31.531Z\"")
  }
}
