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
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import dev.detekt.api.Config
import dev.detekt.test.lintWithContext
import dev.detekt.test.utils.createEnvironment
import org.junit.jupiter.api.Test

class MigratorCarriesMigrationMarkerTest {

  private val rule = MigratorCarriesMigrationMarker(Config.empty)
  private val environment = createEnvironment()

  private fun lint(code: String) = rule.lintWithContext(environment, code.trimIndent(), MigratorStub, DocumentMigratorStub)

  @Test
  fun `accepts a marker between the KDoc and the annotations`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.MongoDbMigrator

      /** Drops an index. */
      // migration: observed-on=2026-12-09
      @Suppress("ClassName")
      class ExampleMigration_1_0_0__1_1_0 : MongoDbMigrator
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `accepts a marker separated from the class by a blank line`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.MongoDbMigrator

      // migration: observed-on=2026-12-09

      class ExampleMigration_1_0_0__1_1_0 : MongoDbMigrator
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a migrator of a base class whose marker is no date`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.DocumentMigrator

      // migration: observed-on=yesterday
      class ExampleMigration_1_0_0__1_1_0(
        val name: String,
      ) : DocumentMigrator()
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("observed-on=yesterday is no date")
  }

  @Test
  fun `accepts an abstract or sealed base, an interface and a class outside the migrator hierarchy`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.MongoDbMigrator

      abstract class ExampleBase : MongoDbMigrator

      sealed class ExampleSealedBase : MongoDbMigrator

      interface ExampleMigratorFamily : MongoDbMigrator

      class ExampleService
      """,
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `flags a migrator below an own base class without a marker`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.MongoDbMigrator

      abstract class ExampleBase : MongoDbMigrator

      sealed class ExampleSealedBase : MongoDbMigrator

      interface ExampleMigratorFamily : MongoDbMigrator

      class ExampleMigration_1_0_0__1_1_0 : ExampleBase()
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("`ExampleMigration_1_0_0__1_1_0` is a migration")
  }

  @Test
  fun `flags a migrator with two markers`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.MongoDbMigrator

      // migration: observed-on=2026-12-01
      // migration: observed-on=2026-12-09
      class ExampleMigration_1_0_0__1_1_0 : MongoDbMigrator
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("more than one")
  }

  @Test
  fun `flags an anonymous migrator`() {
    val findings = lint(
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.DocumentMigrator

      // migration: observed-on=2026-12-09
      val migrators = listOf(object : DocumentMigrator() {})
      """,
    )

    assertThat(findings).hasSize(1)
    assertThat(findings[0].message).contains("An anonymous object is a migration")
  }

  @Test
  fun `flags each direct migrator supertype without type resolution`() {
    val findings = rule.lintWithContext(
      environment,
      """
      package it.neckar.example

      import it.neckar.open.mongodb.migration.DocumentMigrator
      import it.neckar.open.mongodb.migration.DropAndRecreateMigrator
      import it.neckar.open.mongodb.migration.MongoDbMigrator

      class ExampleMigration_1_0_0__1_1_0 : MongoDbMigrator

      open class ExampleMigration_1_1_0__1_2_0 : DocumentMigrator()

      class ExampleMigration_1_2_0__1_3_0 : DropAndRecreateMigrator(schemaType, from, to)
      """.trimIndent(),
    )

    assertThat(findings.map { it.message.substringBefore(" carries no `// migration: observed-on=<YYYY-MM-DD>`") }).containsExactly(
      "`ExampleMigration_1_0_0__1_1_0` is a migration and",
      "`ExampleMigration_1_1_0__1_2_0` is a migration and",
      "`ExampleMigration_1_2_0__1_3_0` is a migration and",
    )
  }

  companion object {
    private val MigratorStub: String = """
      package it.neckar.open.mongodb.migration

      interface MongoDbMigrator
    """.trimIndent()

    private val DocumentMigratorStub: String = """
      package it.neckar.open.mongodb.migration

      abstract class DocumentMigrator : MongoDbMigrator
    """.trimIndent()
  }
}
