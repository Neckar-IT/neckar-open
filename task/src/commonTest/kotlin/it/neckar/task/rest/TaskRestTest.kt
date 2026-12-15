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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.task.Task
import it.neckar.task.TaskAction
import it.neckar.task.TaskExample
import it.neckar.task.TaskStatus
import it.neckar.task.TaskTitle
import it.neckar.task.rest.messages.AssignTaskRequest
import it.neckar.task.rest.messages.AssignTaskRequestExample
import it.neckar.task.rest.messages.CompleteTaskRequest
import it.neckar.task.rest.messages.CompleteTaskRequestExample
import it.neckar.task.rest.messages.NewTaskRequest
import it.neckar.task.rest.messages.NewTaskRequestExample
import it.neckar.task.rest.messages.StartTaskRequest
import it.neckar.task.rest.messages.StartTaskRequestExample
import it.neckar.task.rest.messages.UpsertTaskRequest
import it.neckar.task.rest.messages.UpsertTaskRequestExample
import it.neckar.task.rest.views.NewTaskTemplate
import it.neckar.task.rest.views.NewTaskTemplateExample
import it.neckar.task.rest.views.TaskActionView
import it.neckar.task.rest.views.TaskAssignmentView
import it.neckar.task.rest.views.TaskAssignmentViewExample
import it.neckar.task.rest.views.TaskTableEntry
import it.neckar.task.rest.views.TaskTableEntryExample
import it.neckar.task.rest.views.TaskUserView
import it.neckar.task.rest.views.TaskUserViewExample
import it.neckar.task.rest.views.TaskView
import it.neckar.task.rest.views.TaskViewExample
import it.neckar.task.rest.views.toTableEntry
import it.neckar.task.rest.views.toView
import kotlinx.serialization.KSerializer
import kotlin.test.Test
import kotlin.time.Instant

class TaskRestTest {
  @Test
  fun `every example survives a JSON round trip`() {
    assertRoundTrip(TaskTableEntry.serializer(), TaskTableEntryExample.CheckStatics)
    assertRoundTrip(TaskView.serializer(), TaskViewExample.CheckStatics)
    assertRoundTrip(TaskUserView.serializer(), TaskUserViewExample.Planner)
    assertRoundTrip(TaskAssignmentView.serializer(), TaskAssignmentViewExample.CheckStatics)
    assertRoundTrip(NewTaskRequest.serializer(), NewTaskRequestExample.Empty)
    assertRoundTrip(NewTaskRequest.serializer(), NewTaskRequestExample.CheckStatics)
    assertRoundTrip(NewTaskTemplate.serializer(), NewTaskTemplateExample.CheckStatics)
    assertRoundTrip(UpsertTaskRequest.serializer(), UpsertTaskRequestExample.CreateCheckStatics)
    assertRoundTrip(UpsertTaskRequest.serializer(), UpsertTaskRequestExample.EditCheckStatics)
    assertRoundTrip(AssignTaskRequest.serializer(), AssignTaskRequestExample.ToProjectLead)
    assertRoundTrip(StartTaskRequest.serializer(), StartTaskRequestExample.CheckStatics)
    assertRoundTrip(CompleteTaskRequest.serializer(), CompleteTaskRequestExample.CheckStatics)
  }

  @Test
  fun `a task request and a task status keep their wire names`() {
    assertThat(JsonFormat.Wire.encodeToString(StartTaskRequest.serializer(), StartTaskRequestExample.CheckStatics)).isEqualTo("""{"baseVersion":1}""")
    assertThat(JsonFormat.Wire.encodeToString(TaskStatus.serializer(), TaskStatus.InProgress)).isEqualTo("\"InProgress\"")
  }

  @Test
  fun `the title and a blank description of an upsert arrive trimmed`() {
    val untrimmed: UpsertTaskRequest = UpsertTaskRequestExample.CreateCheckStatics.copy(title = TaskTitle("  Statik prüfen  "), description = "   ")
    val json: String = JsonFormat.Wire.encodeToString(UpsertTaskRequest.serializer(), untrimmed)

    val decoded: UpsertTaskRequest = JsonFormat.Wire.decodeFromString(UpsertTaskRequest.serializer(), json)

    assertThat(decoded.title).isEqualTo(TaskTitle("Statik prüfen"))
    assertThat(decoded.description).isNull()
  }

  @Test
  fun `views resolve the display name of every acting user and carry the status`() {
    val view: TaskView = TaskViewExample.CheckStatics

    assertThat(view.status).isEqualTo(TaskStatus.Assigned)
    assertThat(view.created).isEqualTo(TaskActionView(TaskExample.CheckStatics.created.at, TaskUserViewExample.ProjectLead))
    assertThat(view.assignment?.assignee).isEqualTo(TaskUserViewExample.Planner)
    assertThat(view.assignment?.assigned?.by).isEqualTo(TaskUserViewExample.ProjectLead)
    assertThat(TaskTableEntryExample.CheckStatics.assignee?.displayName).isEqualTo("Anna Planer")
    assertThat(TaskTableEntryExample.CheckStatics.status).isEqualTo(TaskStatus.Assigned)
    assertThat(TaskTableEntryExample.CheckStatics.created.by).isEqualTo(TaskUserViewExample.ProjectLead)
  }

  @Test
  fun `the view of a started, completed and reopened task names time and user of each action`() {
    val started = TaskAction(Instant.parse("2026-12-09T08:00:00Z"), TaskExample.Planner)
    val completed = TaskAction(Instant.parse("2026-12-10T16:00:00Z"), TaskExample.Planner)
    val reopened = TaskAction(Instant.parse("2026-12-11T10:00:00Z"), TaskExample.ProjectLead)
    val completedAgain = TaskAction(Instant.parse("2026-12-12T09:00:00Z"), TaskExample.Planner)

    val view: TaskView = TaskExample.CheckStatics.start(started).complete(completed).reopen(reopened).complete(completedAgain).toView(TaskUserViewExample::displayNameOf)

    assertThat(view.started).isEqualTo(TaskActionView(started.at, TaskUserViewExample.Planner))
    assertThat(view.completed).isEqualTo(TaskActionView(completedAgain.at, TaskUserViewExample.Planner))
    assertThat(view.reopened).isEqualTo(TaskActionView(reopened.at, TaskUserViewExample.ProjectLead))
    assertThat(view.edited).isNull()
    assertRoundTrip(TaskView.serializer(), view)
  }

  @Test
  fun `the view of an edited task names time and user of the edit`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T10:00:00Z"), TaskExample.ProjectLead)

    val view: TaskView = TaskExample.CheckStatics.edit(TaskTitle("Statik des Dachs prüfen"), null, null, edited).toView(TaskUserViewExample::displayNameOf)

    assertThat(view.edited).isEqualTo(TaskActionView(edited.at, TaskUserViewExample.ProjectLead))
    assertRoundTrip(TaskView.serializer(), view)
  }

  @Test
  fun `views of an unassigned task carry no assignee`() {
    val unassigned: Task = TaskExample.CheckStatics.copy(assignment = null)

    assertThat(unassigned.toTableEntry(TaskUserViewExample::displayNameOf).assignee).isNull()
    assertThat(unassigned.toView(TaskUserViewExample::displayNameOf).assignment).isNull()
  }

  private fun <T> assertRoundTrip(serializer: KSerializer<T>, value: T) {
    assertThat(JsonFormat.Wire.decodeFromString(serializer, JsonFormat.Wire.encodeToString(serializer, value))).isEqualTo(value)
  }
}
