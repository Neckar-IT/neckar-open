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
package it.neckar.task.rest

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import it.neckar.task.Task
import it.neckar.task.TaskAction
import it.neckar.task.TaskExample
import it.neckar.task.TaskTitle
import it.neckar.task.rest.messages.UpsertTaskRequest
import it.neckar.task.rest.messages.UpsertTaskRequestExample
import kotlin.test.Test
import kotlin.time.Instant

class UpsertTaskRequestTest {
  private val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T08:00:00Z"), TaskExample.ProjectLead)

  @Test
  fun `a creation stores an open task without assignee`() {
    val task: Task = UpsertTaskRequestExample.CreateCheckStatics.toTask(TaskExample.CheckStatics.created)

    assertThat(task).isEqualTo(TaskExample.CheckStatics.copy(assignment = null))
  }

  @Test
  fun `an edit of a stored task edits title and description and due date and keeps its assignment`() {
    val request: UpsertTaskRequest = UpsertTaskRequestExample.EditCheckStatics

    val task: Task = request.applyTo(TaskExample.CheckStatics, edited)

    assertThat(task).isEqualTo(
      TaskExample.CheckStatics.copy(title = TaskTitle("Statik des Dachs prüfen"), description = request.description, dueDate = request.dueDate, edited = edited)
    )
  }

  @Test
  fun `an edit refuses other references than those of the creation`() {
    val request: UpsertTaskRequest = UpsertTaskRequestExample.EditCheckStatics.copy(references = emptyList())

    assertFailure { request.applyTo(TaskExample.CheckStatics, edited) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `an edit refuses a stored task under another id`() {
    val request: UpsertTaskRequest = UpsertTaskRequestExample.EditCheckStatics.copy(id = Task.Id.random())

    assertFailure { request.applyTo(TaskExample.CheckStatics, edited) }.isInstanceOf<IllegalArgumentException>()
  }
}
