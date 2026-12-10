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
package it.neckar.task

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import kotlin.test.Test

class TaskReferenceTest {
  @Test
  fun `writes and reads a reference to an entity in a lifecycle state`() {
    assertRoundTrip(
      "BookOrder/0c6f2b1e-5d4a-4e8b-9f3c-7a1d2e3f4b5c#status=Finalized",
      TaskReference(root("BookOrder", "0c6f2b1e-5d4a-4e8b-9f3c-7a1d2e3f4b5c"), state = state("status", "Finalized")),
    )
  }

  @Test
  fun `writes and reads a reference to an embedded object with a lifecycle state of its own`() {
    assertRoundTrip(
      "PvProjectConfiguration/3b9d0f62-1e47-4a8c-b5d3-7c2e91a04f58/gridAssessment#registration=Requested",
      TaskReference(
        root("PvProjectConfiguration", "3b9d0f62-1e47-4a8c-b5d3-7c2e91a04f58"),
        listOf(TaskReference.PathSegment(TaskReference.PropertyName("gridAssessment"))),
        state("registration", "Requested"),
      ),
    )
  }

  @Test
  fun `writes and reads a reference to a row of an embedded list`() {
    assertRoundTrip(
      "PvProject/7e2a9c41-0b3d-4f6e-8a1c-5d9b2e4f7a30/workflowSteps[RoofAssembly]",
      TaskReference(
        root("PvProject", "7e2a9c41-0b3d-4f6e-8a1c-5d9b2e4f7a30"),
        listOf(TaskReference.PathSegment(TaskReference.PropertyName("workflowSteps"), TaskReference.RowKey("RoofAssembly"))),
      ),
    )
  }

  @Test
  fun `refuses a blank name and a name with a reserved character`() {
    assertFailure { TaskReference.EntityType(" ") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskReference.EntityId("a/b") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskReference.PropertyName("editions[") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskReference.RowKey("a#b") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { LifecycleStateReference.Axis("status=") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { LifecycleStateReference.State(" ") }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `refuses to read a reference without entity id or with a malformed state`() {
    assertFailure { TaskReference.parse("BookOrder") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskReference.parse("BookOrder/0c6f2b1e#status") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskReference.parse("Book/0c6f2b1e/editions[a]b") }.isInstanceOf<IllegalArgumentException>()
  }

  private fun assertRoundTrip(text: String, reference: TaskReference) {
    assertThat(reference.toString()).isEqualTo(text)
    assertThat(TaskReference.parse(text)).isEqualTo(reference)
  }

  private fun root(entityType: String, entityId: String): TaskReference.Root {
    return TaskReference.Root(TaskReference.EntityType(entityType), TaskReference.EntityId(entityId))
  }

  private fun state(axis: String, state: String): LifecycleStateReference {
    return LifecycleStateReference(LifecycleStateReference.Axis(axis), LifecycleStateReference.State(state))
  }
}
