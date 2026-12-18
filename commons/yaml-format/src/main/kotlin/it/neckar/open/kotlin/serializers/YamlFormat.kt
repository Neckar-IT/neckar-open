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

import com.charleskorn.kaml.AmbiguousQuoteStyle
import com.charleskorn.kaml.MultiLineStringStyle
import com.charleskorn.kaml.PolymorphismStyle
import com.charleskorn.kaml.SingleLineStringStyle
import com.charleskorn.kaml.Yaml

/**
 * The two YAML formats of this repository. Only a foreign format with a further setting derives from [Foreign]; the Detekt
 * rule `YamlFromYamlFormat` enforces it.
 */
object YamlFormat {
  /** The longest document in characters either format reads; a longer one fails the read. */
  const val MaximumDocumentLength: Int = 4 * 1024 * 1024

  /** A format this repository defines, read and written: an unknown key fails, naming file and key. */
  val Strict: Yaml = Yaml {
    codePointLimit = MaximumDocumentLength
    encodeDefaults = false
    polymorphismStyle = PolymorphismStyle.Property
    breakScalarsAt = Int.MAX_VALUE
    singleLineStringStyle = SingleLineStringStyle.PlainExceptAmbiguous
    ambiguousQuoteStyle = AmbiguousQuoteStyle.SingleQuoted
    multiLineStringStyle = MultiLineStringStyle.Literal
    sequenceBlockIndent = 2
  }

  /** [Strict] dropping unknown keys, for a format a sender outside this repository defines and extends. */
  val Foreign: Yaml = Yaml(Strict) {
    strictMode = false
  }
}
