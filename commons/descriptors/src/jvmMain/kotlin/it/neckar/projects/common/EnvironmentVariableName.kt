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
package it.neckar.projects.common

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * The name of a process environment variable, e.g. `GITLAB_ACCESS_TOKEN`.
 *
 * Implements [java.io.Serializable], so Gradle can fingerprint it as a task `@Input`.
 */
@JvmInline
@Serializable
value class EnvironmentVariableName(val value: String) : Comparable<EnvironmentVariableName>, java.io.Serializable {
  init {
    require(ValidName.matches(value)) { "EnvironmentVariableName must match ${ValidName.pattern}, was '$value'" }
  }

  override fun compareTo(other: EnvironmentVariableName): Int {
    return value.compareTo(other.value)
  }

  override fun toString(): String = value

  private companion object {
    private const val serialVersionUID: Long = 1L

    /** A portable shell variable name; `DEV_REQUIRED_ENV` in `dev-config.env` joins several with spaces. Lower case is allowed, as `ORG_GRADLE_PROJECT_<property>` keeps the case of the property. */
    val ValidName: Regex = Regex("[A-Za-z_][A-Za-z0-9_]*")
  }
}
