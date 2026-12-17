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
package it.neckar.detekt

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import dev.detekt.api.Config
import dev.detekt.test.lintWithContext
import dev.detekt.test.utils.createEnvironment
import org.junit.jupiter.api.Test

class RedundantCrossLayerTest {

  private val rule = RedundantCrossLayer(Config.empty)
  private val environment = createEnvironment()

  private fun lint(code: String) = rule.lintWithContext(environment, code.trimIndent(), DomainMustNotBeSerializableTest.CrossLayerStub)

  @Test
  fun `reports an annotated enum class`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("status shown everywhere")
      enum class BookStatus { Draft, Published }
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("an enum class")
  }

  @Test
  fun `reports an annotated value class`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("id shared by every layer")
      @JvmInline
      value class BookId(val value: String)
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("a value class")
  }

  @Test
  fun `reports an annotated Like interface`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("read model")
      interface BookLike
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("a *Like interface")
  }

  @Test
  fun `reports an annotated leaf of an annotated sealed parent`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("hash scheme persisted with the hash")
      sealed interface HashScheme {
        @CrossLayer("hash scheme persisted with the hash")
        data class Pbkdf2(val iterations: Int) : HashScheme
      }
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("Pbkdf2")
    assertThat(findings[0].message).contains("inherits the exemption of its enclosing supertype")
  }

  @Test
  fun `accepts an annotated nested class of a foreign supertype`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      interface ValidationError

      @CrossLayer("embedded in entity and view")
      data class Address(val street: String) {
        @CrossLayer("validation error of the address")
        data class Error(val field: String) : ValidationError
      }
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports only the Like parent when its nested class relies on the parent annotation`() {
    // Deleting the parent's redundant annotation would take the exemption of `Snapshot` with it.
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("read model")
      interface BookLike {
        @CrossLayer("snapshot shared by every layer")
        data class Snapshot(val title: String) : BookLike
      }
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`BookLike`")
  }

  @Test
  fun `reports a leaf under an unannotated nested parent of an annotated parent`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("hash scheme persisted with the hash")
      sealed interface HashScheme {
        sealed interface Salted : HashScheme {
          @CrossLayer("salted hash scheme persisted with the hash")
          data class Pbkdf2(val iterations: Int) : Salted
        }
      }
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`Pbkdf2`")
  }

  @Test
  fun `reports a leaf whose annotated supertype encloses it two levels up`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("hash scheme persisted with the hash")
      sealed interface HashScheme {
        object Schemes {
          @CrossLayer("hash scheme persisted with the hash")
          data class Pbkdf2(val iterations: Int) : HashScheme
        }
      }
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`Pbkdf2`")
  }

  @Test
  fun `accepts an annotated nested class of an unannotated parent`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      sealed interface HashScheme {
        @CrossLayer("hash scheme persisted with the hash")
        data class Pbkdf2(val iterations: Int) : HashScheme
      }
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `accepts an annotated class whose annotated supertype does not enclose it`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("shared contract")
      interface Shared

      @CrossLayer("shared implementation")
      data class Impl(val value: String) : Shared
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `accepts an annotated nested class that reaches the annotated parent through a top-level type`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("hash scheme persisted with the hash")
      sealed interface HashScheme {
        @CrossLayer("hash scheme persisted with the hash")
        data class Pbkdf2(val iterations: Int) : Salted
      }

      sealed interface Salted : HashScheme
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `accepts an annotated class whose name ends in Like`() {
    val findings = lint(
      """
      package it.neckar.example.book

      import it.neckar.open.annotations.CrossLayer

      @CrossLayer("read model")
      data class BookLike(val title: String)
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `accepts a value class without CrossLayer`() {
    val findings = lint(
      """
      package it.neckar.example.book

      @JvmInline
      value class BookId(val value: String)
      """,
    )

    assertThat(findings).isEmpty()
  }
}
