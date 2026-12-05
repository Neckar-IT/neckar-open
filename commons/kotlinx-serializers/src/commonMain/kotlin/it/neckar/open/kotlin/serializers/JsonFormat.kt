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
package it.neckar.open.kotlin.serializers

import kotlinx.serialization.json.Json

/**
 * The JSON formats this repository defines, plus [Foreign] for a payload whose format a sender outside it defines.
 * The purpose of the output picks the constant, never the environment: a hash over a body sees the same bytes everywhere.
 */
object JsonFormat {
  /**
   * API payload (HTTP body, message between own services, MCP): omits a value equal to its default, writes null.
   */
  val Wire: Json = Json {
    encodeDefaults = false
    explicitNulls = true
    ignoreUnknownKeys = false
  }

  /**
   * [Wire] indented by two spaces: a payload in a log, a diagnosis, an example in the documentation.
   */
  val WirePretty: Json = pretty(Wire)

  /**
   * [Wire] dropping unknown keys: a payload whose format a sender outside this repository defines and extends.
   * The declaration using it names that sender with `@ForeignFormat(sender = "…")`.
   * A type it decodes declares each field as the sender sends it, without a default (ADL 0263).
   */
  val Foreign: Json = Json(from = Wire) {
    ignoreUnknownKeys = true
  }

  /**
   * Stored record (one JSON Lines row per document): carries every value, defaults included.
   */
  val WithDefaults: Json = Json(from = Wire) {
    encodeDefaults = true
  }

  /**
   * [WithDefaults] indented by two spaces: a file under `data/`, a report, a state file.
   */
  val WithDefaultsPretty: Json = pretty(WithDefaults)
}

private fun pretty(format: Json): Json = Json(from = format) {
  prettyPrint = true
  prettyPrintIndent = "  "
}
