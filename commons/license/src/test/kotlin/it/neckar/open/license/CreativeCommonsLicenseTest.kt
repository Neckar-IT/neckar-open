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
import java.util.Locale

class CreativeCommonsLicenseTest {
  @Test
  fun testLicenseUrlTranslated() {
    assertThat(License.CC_BY.getUrl(Locale.GERMAN).toString()).isEqualTo("http://creativecommons.org/licenses/by/3.0/de")
    assertThat(License.CC_BY_NC_ND.getUrl(Locale.GERMAN).toString()).isEqualTo("http://creativecommons.org/licenses/by-nc-nd/3.0/de")
  }

  @Test
  fun `the permissions follow from the allowed modifications and the commercial restriction`() {
    val permissions = License.CC_LICENSES.associate { license ->
      license.id to Permissions(license.isDerivedWorkAllowed, license.isSharedAlikeDerivedWorkAllowed, license.isUsableCommercially)
    }

    assertThat(permissions).isEqualTo(
      mapOf(
        "CC-BY" to Permissions(derivedWork = true, sharedAlikeDerivedWork = true, commercialUse = true),
        "CC-BY-SA" to Permissions(derivedWork = false, sharedAlikeDerivedWork = true, commercialUse = true),
        "CC-BY-ND" to Permissions(derivedWork = false, sharedAlikeDerivedWork = false, commercialUse = true),
        "CC-BY-NC" to Permissions(derivedWork = true, sharedAlikeDerivedWork = true, commercialUse = false),
        "CC-BY-NC-SA" to Permissions(derivedWork = false, sharedAlikeDerivedWork = true, commercialUse = false),
        "CC-BY-NC-ND" to Permissions(derivedWork = false, sharedAlikeDerivedWork = false, commercialUse = false),
      )
    )
  }

  @Test
  fun testResolve() {
    assertThat(CreativeCommonsLicense[License.CC_BY_NC_ND.id]).isSameInstanceAs(License.CC_BY_NC_ND)
  }

  @Test
  fun `resolving is limited to the creative commons licenses`() {
    assertFailure {
      CreativeCommonsLicense[License.GPL_3.id]
    }
      .isInstanceOf(IllegalArgumentException::class)
      .hasMessage("No license found for id <GPLv3>")
  }

  private data class Permissions(val derivedWork: Boolean, val sharedAlikeDerivedWork: Boolean, val commercialUse: Boolean)
}
