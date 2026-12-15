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
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Test

class TransactionControlOnlyInMongoDbPackageTest {

  private val rule = TransactionControlOnlyInMongoDbPackage(Config.empty)

  @Test
  fun `flags each transaction control call on the session of a transaction block`() {
    val findings = rule.lint(
      """
      package example.service

      suspend fun store(connection: Connection) {
        connection.withTransaction {
          val session = contextOf<ActiveTransaction>().clientSession
          session.commitTransaction()
          session.startTransaction()
          session.abortTransaction()
        }
      }
      """.trimIndent(),
    )

    assertThat(findings.map { it.message }).containsExactly(
      "commitTransaction belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
      "startTransaction belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
      "abortTransaction belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
    )
  }

  @Test
  fun `flags a reference to a transaction control function`() {
    val findings = rule.lint(
      """
      package example.service

      fun commitAll(sessions: List<ClientSession>) {
        sessions.forEach(ClientSession::commitTransaction)
      }
      """.trimIndent(),
    )

    assertThat(findings.map { it.message }).containsExactly(
      "commitTransaction belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
    )
  }

  @Test
  fun `ignores the transaction control of the mongodb package and its subpackages`() {
    val findings = listOf("it.neckar.open.mongodb", "it.neckar.open.mongodb.testcontainer").flatMap { packageName ->
      rule.lint(
        """
        package $packageName

        suspend fun run(session: ClientSession) {
          session.startTransaction()
          session.commitTransaction()
        }
        """.trimIndent(),
      )
    }

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a package that only shares the prefix of the mongodb package`() {
    val findings = rule.lint(
      """
      package it.neckar.open.mongodbtools

      suspend fun run(session: ClientSession) {
        session.commitTransaction()
      }
      """.trimIndent(),
    )

    assertThat(findings.map { it.message }).containsExactly(
      "commitTransaction belongs to withTransaction, which starts, commits and aborts the transaction: return from its block, or throw to abort it",
    )
  }
}
