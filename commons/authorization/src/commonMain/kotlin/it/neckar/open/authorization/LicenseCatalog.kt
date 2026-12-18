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
package it.neckar.open.authorization

/**
 * Every [License] a product declares. A tenant stores only labels, so a changed [License] applies
 * to every tenant with the next deployment.
 */
class LicenseCatalog(val licenses: List<License>) {
  private val byLabel: Map<LicenseLabel, License> = licenses.associateBy { it.label }

  init {
    require(byLabel.size == licenses.size) {
      "License labels must be unique: ${licenses.groupBy { it.label }.filterValues { it.size > 1 }.keys}"
    }
  }

  operator fun contains(label: LicenseLabel): Boolean = label in byLabel

  /**
   * The grants of a tenant that holds [labels]: every module that at least one of the licenses
   * contains. Fails on a label the catalog does not know.
   */
  fun grantsOf(labels: Collection<LicenseLabel>): TenantGrants {
    val modules = labels.flatMapTo(mutableSetOf()) { label ->
      val license = requireNotNull(byLabel[label]) { "Unknown license <$label>" }
      license.modules
    }
    return TenantGrants(modules)
  }

  companion object {
    /**
     * The catalog of a product without licenses — no module is licensed.
     */
    val Empty: LicenseCatalog = LicenseCatalog(emptyList())
  }
}
