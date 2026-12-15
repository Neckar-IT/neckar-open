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
package it.neckar.rest

import assertk.assertThat
import assertk.assertions.isEqualTo
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.rest.draft.UsedBy
import it.neckar.rest.draft.UsedByCount
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test

class ArchiveResponseTest {
  private val archived: ArchiveResponse<TestUsedByEntityType> = ArchiveResponse.archived(
    UsedBy(listOf(UsedByCount(type = TestUsedByEntityType.Book, activeCount = 2, activeConfirmedCount = 1, activeDraftCount = 1, archivedCount = 3))),
  )

  /**
   * Ktor's `call.respond<T>` resolves the serializer from the [kotlin.reflect.KType] of `T`.
   */
  @Test
  fun `serializer resolved from the type argument keeps the enum serializer`() {
    val json = JsonFormat.Wire.encodeToString(serializer<ArchiveResponse<TestUsedByEntityType>>(), archived)

    assertThat(json).isEqualTo(
      """{"type":"good","usedBy":{"counts":[{"type":"Book","activeCount":2,"activeConfirmedCount":1,"activeDraftCount":1,"archivedCount":3}]}}""",
    )
    assertThat(JsonFormat.Wire.decodeFromString<ArchiveResponse<TestUsedByEntityType>>(json)).isEqualTo(archived)
    assertThat(JsonFormat.Wire.encodeToString<ArchiveResponse<TestUsedByEntityType>>(ArchiveResponse.alreadyArchived())).isEqualTo("""{"type":"bad/AlreadyArchived"}""")
    assertThat(JsonFormat.Wire.decodeFromString<ArchiveResponse<TestUsedByEntityType>>("""{"type":"bad/AlreadyArchived"}""")).isEqualTo(ArchiveResponse.alreadyArchived())
    assertThat(JsonFormat.Wire.encodeToString<ArchiveResponse<TestUsedByEntityType>>(ArchiveResponse.notFound())).isEqualTo("""{"type":"bad/NotFound"}""")
    assertThat(JsonFormat.Wire.decodeFromString<ArchiveResponse<TestUsedByEntityType>>("""{"type":"bad/NotFound"}""")).isEqualTo(ArchiveResponse.notFound())
  }

  @Serializable
  private enum class TestUsedByEntityType {
    Book,
  }
}
