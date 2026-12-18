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
package it.neckar.openauthorization

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import assertk.assertions.messageContains
import it.neckar.open.authorization.License
import it.neckar.open.authorization.LicenseCatalog
import it.neckar.open.authorization.LicenseLabel
import it.neckar.open.authorization.Module
import it.neckar.open.authorization.ModuleKey
import org.junit.jupiter.api.Test

class LicenseCatalogTest {
  private data object BookOrders : Module {
    override val key = ModuleKey("patterns:book-orders")
  }

  private data object Invoices : Module {
    override val key = ModuleKey("patterns:invoices")
  }

  private val catalog = LicenseCatalog(
    listOf(
      License(LicenseLabel("Basic"), emptySet()),
      License(LicenseLabel("BookOrders"), setOf(BookOrders.key)),
      License(LicenseLabel("Office"), setOf(BookOrders.key, Invoices.key)),
    )
  )

  @Test
  fun `grants the union of the modules of every license`() {
    val grants = catalog.grantsOf(listOf(LicenseLabel("BookOrders"), LicenseLabel("Office")))

    assertThat(grants.modules).containsExactlyInAnyOrder(BookOrders.key, Invoices.key)
  }

  @Test
  fun `a license without modules grants none`() {
    val grants = catalog.grantsOf(listOf(LicenseLabel("Basic")))

    assertThat(grants.modules).isEmpty()
    assertThat(BookOrders in grants).isFalse()
  }

  @Test
  fun `a tenant without licenses gets no module`() {
    assertThat(catalog.grantsOf(emptyList()).modules).isEmpty()
  }

  @Test
  fun `contains checks the module key`() {
    assertThat(BookOrders in catalog.grantsOf(listOf(LicenseLabel("BookOrders")))).isTrue()
  }

  @Test
  fun `rejects an unknown label`() {
    assertFailure { catalog.grantsOf(listOf(LicenseLabel("Gold"))) }.messageContains("Unknown license <Gold>")
  }

  @Test
  fun `rejects duplicate labels`() {
    assertFailure {
      LicenseCatalog(listOf(License(LicenseLabel("Basic"), emptySet()), License(LicenseLabel("Basic"), setOf(BookOrders.key))))
    }.messageContains("must be unique")
  }

  @Test
  fun `module key follows the format of capability keys`() {
    assertFailure { ModuleKey("book-orders") }.messageContains("does not match")
  }
}
