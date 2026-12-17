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

import com.charleskorn.kaml.SingleLineStringStyle
import com.charleskorn.kaml.Yaml

/**
 * The YAML formats this repository defines, plus [Foreign] for a file whose format a sender outside it defines.
 * A format with a further setting derives from one of them: `Yaml(YamlFormat.RepositoryFile) { polymorphismStyle = … }`.
 */
object YamlFormat {
  /**
   * A format this repository defines, read and written: an unknown key fails, naming file and key; defaults are written.
   */
  val Strict: Yaml = Yaml

  /**
   * [Strict] dropping unknown keys: a file whose format a sender outside this repository defines and extends.
   * The declaration using it names that sender with `@ForeignFormat(sender = "…")`.
   */
  val Foreign: Yaml = Yaml(Strict) {
    strictMode = false
  }

  /**
   * A file under version control: defaults omitted, every scalar on one line and quoted only where a reader would take it for
   * another type, list items indented under their key.
   */
  val RepositoryFile: Yaml = Yaml(Strict) {
    encodeDefaults = false
    breakScalarsAt = Int.MAX_VALUE
    singleLineStringStyle = SingleLineStringStyle.PlainExceptAmbiguous
    sequenceBlockIndent = 2
  }

  /**
   * [RepositoryFile] with every single-line string double-quoted: a file a pull from a provider writes, such as a DNS zone or a
   * mail domain, whose names `@` and `*` stay strings to every reader.
   */
  val RepositoryFileDoubleQuoted: Yaml = Yaml(RepositoryFile) {
    singleLineStringStyle = SingleLineStringStyle.DoubleQuoted
  }
}
