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
package it.neckar.open.image

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResolutionTest {
  @Test
  fun `the aspect ratio of a resolution is the predefined ratio`() {
    assertEquals(AspectRatio.AR_4_3, Resolution(1024, 768).aspectRatio)
  }

  @Test
  fun testSelect() {
    assertEquals(AspectRatio.AR_4_3, AspectRatio[4.0, 3.0])
    assertEquals(AspectRatio.AR_4_3, AspectRatio[400.0, 300.0])
    assertEquals(AspectRatio.AR_5_4, AspectRatio[1280.0, 1024.0])
    assertEquals(1.0, AspectRatio[1.0, 17.0].widthFactor, 0.0)
    assertEquals(17.0, AspectRatio[1.0, 17.0].heightFactor, 0.0)
  }

  @Test
  fun `a camera resolution close to 3 to 2 selects the predefined ratio`() {
    assertEquals(AspectRatio.AR_3_2, AspectRatio[4256.0, 2832.0])
  }

  @Test
  fun `the width decides the order before the height`() {
    assertTrue(Resolution(100, 100).compareTo(Resolution(100, 100)) == 0)
    assertTrue(Resolution(100, 100) < Resolution(100, 101))
    assertTrue(Resolution(100, 100) > Resolution(100, 99))
    assertTrue(Resolution(100, 100) < Resolution(101, 99))
    assertTrue(Resolution(100, 100) > Resolution(99, 101))
  }
}
