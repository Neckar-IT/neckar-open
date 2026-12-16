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
package it.neckar.open.license

import assertk.*
import assertk.assertions.*
import org.junit.jupiter.api.Test

class LicenseTest {
  @Test
  fun `licenses are equal by id`() {
    assertThat(License("GPLv3", "Another name")).isEqualTo(License.GPL_3)
    assertThat(License.PUBLIC_DOMAIN).isNotEqualTo(License.ALL_RIGHTS_RESERVED)
    assertThat(License.PUBLIC_DOMAIN as Any).isNotEqualTo("PUBLIC_DOMAIN")
  }

  @Test
  fun testResolve() {
    assertThat(License[License.GPL_3.id]).isSameInstanceAs(License.GPL_3)
    assertThat(License[License.CC_BY_NC_ND.id]).isSameInstanceAs(License.CC_BY_NC_ND)
  }

  @Test
  fun `resolving an unknown id fails`() {
    assertFailure {
      License["does not exist"]
    }
      .isInstanceOf(IllegalArgumentException::class)
      .hasMessage("No license found for id <does not exist>")
  }

  @Test
  fun testToString() {
    assertThat(License.APACHE_20.toString()).isEqualTo("Apache License 2.0 (APACHE 2.0)")
  }
}
