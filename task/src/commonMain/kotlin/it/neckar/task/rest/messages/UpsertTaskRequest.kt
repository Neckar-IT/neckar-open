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
package it.neckar.task.rest.messages

import it.neckar.datetime.minimal.LocalDate
import it.neckar.open.serialization.TrimmedStringOrNull
import it.neckar.open.unit.number.Positive
import it.neckar.open.unit.other.B
import it.neckar.rest.RestRequest
import it.neckar.rest.versioning.DocumentVersion
import it.neckar.rest.versioning.HasBaseDocumentVersion
import it.neckar.task.Task
import it.neckar.task.TaskAction
import it.neckar.task.TaskReference
import kotlinx.serialization.Serializable

/**
 * Creates the task [id] or edits its title, description and due date, the `PUT /{id}` of the task route of a product.
 * The assignee changes through [AssignTaskRequest] only, so a new task starts open.
 */
@Serializable
data class UpsertTaskRequest(
  val id: Task.Id,
  val title: TrimmedTaskTitle,
  val description: TrimmedStringOrNull,
  val dueDate: LocalDate?,
  /** Set by the creation; an edit states the references of the stored task. */
  val references: List<TaskReference>,
  /** The version the client loaded, from [it.neckar.task.rest.views.TaskView.currentVersion]; `null` states that the client creates the task. */
  override val baseVersion: DocumentVersion?,
) : HasBaseDocumentVersion,
  RestRequest {
  fun applyTo(existing: Task, edited: TaskAction): Task {
    require(existing.id == id) { "Task $id is requested, the stored task is ${existing.id}" }
    require(existing.references == references) { "Task $id keeps the references of its creation ${existing.references}, the request states $references" }
    return existing.edit(title, description, dueDate, edited)
  }

  /** Builds an open task without assignee when no task is stored under [id]. */
  fun toTask(created: TaskAction): Task = Task(
    id = id,
    title = title,
    description = description,
    references = references,
    created = created,
    dueDate = dueDate,
    assignment = null,
    started = null,
    completed = null,
    reopened = null,
    edited = null,
  )

  companion object {
    /** The largest body the upsert route of a product accepts: a title, a free-text description and a few references, with headroom. */
    val MaximumBodySize: @B @Positive Long = 64L * 1024
  }
}
