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
package it.neckar.task.rest.views

import it.neckar.datetime.minimal.LocalDate
import it.neckar.open.annotations.DataView
import it.neckar.open.user.UserId
import it.neckar.rest.versioning.DocumentVersion
import it.neckar.task.Task
import it.neckar.task.TaskReference
import it.neckar.task.TaskStatus
import it.neckar.task.TaskTitle
import it.neckar.task.TaskUpsertSource
import kotlinx.serialization.Serializable

@DataView("Detail page of a task")
@Serializable
data class TaskView(
  override val id: Task.Id,
  override val title: TaskTitle,
  override val description: String?,
  override val references: List<TaskReference>,
  val status: TaskStatus,
  val created: TaskActionView,
  override val dueDate: LocalDate?,
  val assignment: TaskAssignmentView?,
  val started: TaskActionView?,
  val completed: TaskActionView?,
  val reopened: TaskActionView?,
  val edited: TaskActionView?,
  val currentVersion: DocumentVersion,
) : TaskUpsertSource

fun Task.toView(displayNameOf: (UserId) -> String): TaskView {
  return TaskView(
    id = id,
    title = title,
    description = description,
    references = references,
    status = status,
    created = created.toView(displayNameOf),
    dueDate = dueDate,
    assignment = assignment?.toView(displayNameOf),
    started = started?.toView(displayNameOf),
    completed = completed?.toView(displayNameOf),
    reopened = reopened?.toView(displayNameOf),
    edited = edited?.toView(displayNameOf),
    currentVersion = currentVersion,
  )
}
