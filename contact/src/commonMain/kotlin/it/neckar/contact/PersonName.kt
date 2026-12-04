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
package it.neckar.contact

/**
 * The last name is never blank; the first name is `null` or not blank.
 */
data class PersonName(
  val firstName: String?,
  val lastName: String,
) {
  init {
    require(lastName.isNotBlank()) { "The last name <$lastName> must not be blank" }
    require(firstName == null || firstName.isNotBlank()) { "The first name <$firstName> must be null or not blank" }
  }

  companion object {
    /**
     * Splits [fullName] at every [Char.isWhitespace] character, the no-break space included: the last word is the last name,
     * the words before it, joined by one space, the first name. A single word leaves the first name `null`.
     *
     * @throws IllegalArgumentException when [fullName] holds no word
     */
    fun parse(fullName: String): PersonName {
      val words = fullName.map { if (it.isWhitespace()) ' ' else it }.joinToString("").split(' ').filter { it.isNotEmpty() }
      require(words.isNotEmpty()) { "The full name <$fullName> holds no word" }
      return PersonName(firstName = words.dropLast(1).joinToString(" ").ifEmpty { null }, lastName = words.last())
    }
  }
}
