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

import it.neckar.datetime.minimal.LocalDate
import it.neckar.open.kotlin.lang.requireNotNull
import it.neckar.open.user.UserId
import it.neckar.rest.versioning.DocumentVersion
import it.neckar.uuid.NativeUuid
import it.neckar.uuid.ValueClassUuid
import it.neckar.uuid.randomUuid4
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * A piece of work a product assigns to at most one person, with references to the entities it concerns.
 */
data class Task(
  val id: Id,
  val title: TaskTitle,
  val description: String?,
  /** The entities and lifecycle states the task concerns; empty for a task without context. */
  val references: List<TaskReference>,
  val created: TaskAction,
  val dueDate: LocalDate?,
  /** The current assignment only; a new assignment replaces it. */
  val assignment: TaskAssignment?,
  /** Empty for a task completed without an explicit start. */
  val started: TaskAction?,
  val completed: TaskAction?,
  /** The latest reopening; a later completion leaves it in place. */
  val reopened: TaskAction?,
  /** The latest edit of title, description or due date. */
  val edited: TaskAction?,
  val currentVersion: DocumentVersion = DocumentVersion.Initial,
) {
  init {
    assignment?.let { require(it.assigned.at >= created.at) { "Task $id is assigned at ${it.assigned.at}, before its creation at ${created.at}" } }
    started?.let { require(it.at >= created.at) { "Task $id is started at ${it.at}, before its creation at ${created.at}" } }
    completed?.let { require(it.at >= created.at) { "Task $id is completed at ${it.at}, before its creation at ${created.at}" } }
    reopened?.let { require(it.at >= created.at) { "Task $id is reopened at ${it.at}, before its creation at ${created.at}" } }
    edited?.let { require(it.at >= created.at) { "Task $id is edited at ${it.at}, before its creation at ${created.at}" } }
    if (started != null && completed != null) {
      require(completed.at >= started.at) { "Task $id is completed at ${completed.at}, before its start at ${started.at}" }
    }
    if (reopened != null && completed != null) {
      require(completed.at >= reopened.at) { "Task $id is completed at ${completed.at}, before its reopening at ${reopened.at}" }
    }
    if (edited != null && completed != null) {
      require(completed.at >= edited.at) { "Task $id is completed at ${completed.at}, before its edit at ${edited.at}" }
    }
  }

  val isOpen: Boolean
    get() = completed == null

  val isStarted: Boolean
    get() = started != null

  /** A start outranks the assignment, so a task started without assignee is [TaskStatus.InProgress]. */
  val status: TaskStatus
    get() = when {
      completed != null -> TaskStatus.Completed
      started != null -> TaskStatus.InProgress
      assignment != null -> TaskStatus.Assigned
      else -> TaskStatus.Open
    }

  fun assignTo(assignee: UserId, assigned: TaskAction): Task {
    return copy(assignment = TaskAssignment(assignee, assigned))
  }

  fun start(started: TaskAction): Task {
    require(isOpen) { "Task $id is completed at ${completed?.at}" }
    require(isStarted.not()) { "Task $id is already started at ${this.started?.at}" }
    return copy(started = started)
  }

  /** Completes the task with or without a start before; [started] stays as it is. */
  fun complete(completed: TaskAction): Task {
    require(isOpen) { "Task $id is already completed at ${this.completed?.at}" }
    return copy(completed = completed)
  }

  /** Opens a completed task again; [started] stays, because the task was in progress before. */
  fun reopen(reopened: TaskAction): Task {
    val completed: TaskAction = this.completed.requireNotNull { "Task $id is open" }
    require(reopened.at >= completed.at) { "Task $id is reopened at ${reopened.at}, before its completion at ${completed.at}" }
    return copy(completed = null, reopened = reopened)
  }

  /** An edit that changes nothing is checked like any edit and records no [edited]. */
  fun edit(title: TaskTitle, description: String?, dueDate: LocalDate?, edited: TaskAction): Task {
    require(isOpen) { "Task $id is completed at ${completed?.at}" }
    this.edited?.let { require(edited.at >= it.at) { "Task $id is edited at ${edited.at}, before its latest edit at ${it.at}" } }
    reopened?.let { require(edited.at >= it.at) { "Task $id is edited at ${edited.at}, before its reopening at ${it.at}" } }
    val changed: Task = copy(title = title, description = description, dueDate = dueDate, edited = edited)
    return if (title == this.title && description == this.description && dueDate == this.dueDate) this else changed
  }

  @Serializable
  @JvmInline
  value class Id(override val uuid: NativeUuid) : ValueClassUuid {
    override fun toString(): String = uuid.toHexDashString()

    companion object {
      fun random(): Id = Id(randomUuid4())
    }
  }
}
