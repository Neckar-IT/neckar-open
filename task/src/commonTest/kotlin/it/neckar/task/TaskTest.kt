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
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import it.neckar.datetime.minimal.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class TaskTest {
  private val task: Task = TaskExample.CheckStatics

  private val started: TaskAction = TaskAction(Instant.parse("2026-12-09T08:00:00Z"), TaskExample.Planner)

  private val completed: TaskAction = TaskAction(Instant.parse("2026-12-10T16:00:00Z"), TaskExample.Planner)

  private val reopened: TaskAction = TaskAction(Instant.parse("2026-12-11T10:00:00Z"), TaskExample.ProjectLead)

  private fun beforeCreation(): TaskAction = TaskAction(task.created.at - 1.hours, TaskExample.Planner)

  @Test
  fun `each action records its time and the acting user`() {
    val reassigned: TaskAction = TaskAction(Instant.parse("2026-12-08T12:00:00Z"), TaskExample.Planner)

    val done: Task = task.assignTo(TaskExample.ProjectLead, reassigned).start(started).complete(completed)

    assertThat(done.assignment).isEqualTo(TaskAssignment(TaskExample.ProjectLead, reassigned))
    assertThat(done.started).isEqualTo(started)
    assertThat(done.completed).isEqualTo(completed)
    assertThat(done.reopen(reopened).reopened).isEqualTo(reopened)
  }

  @Test
  fun `refuses every action before the creation`() {
    assertFailure { task.assignTo(TaskExample.Planner, beforeCreation()) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.start(beforeCreation()) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.complete(beforeCreation()) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.copy(reopened = beforeCreation()) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.edit(task.title, task.description, task.dueDate, beforeCreation()) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `edit replaces title, description and due date and records the edit`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T10:00:00Z"), TaskExample.ProjectLead)

    val changed: Task = task.start(started).edit(TaskTitle("Statik des Dachs prüfen"), null, LocalDate(2026, 12, 18), edited)

    assertThat(changed.title).isEqualTo(TaskTitle("Statik des Dachs prüfen"))
    assertThat(changed.description).isNull()
    assertThat(changed.dueDate).isEqualTo(LocalDate(2026, 12, 18))
    assertThat(changed.edited).isEqualTo(edited)
    assertThat(changed.status).isEqualTo(TaskStatus.InProgress)
  }

  @Test
  fun `refuses an edit before the latest edit and before the reopening`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T10:00:00Z"), TaskExample.ProjectLead)

    assertFailure { task.edit(TaskTitle("Statik des Dachs prüfen"), task.description, task.dueDate, edited).edit(task.title, task.description, task.dueDate, started) }
      .isInstanceOf<IllegalArgumentException>()
    assertFailure { task.complete(completed).reopen(reopened).edit(task.title, task.description, task.dueDate, edited) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `refuses a completion before the latest edit`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-10T10:00:00Z"), TaskExample.ProjectLead)

    assertFailure { task.edit(TaskTitle("Statik des Dachs prüfen"), task.description, task.dueDate, edited).complete(started) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `completion and reopening keep the latest edit`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T10:00:00Z"), TaskExample.ProjectLead)
    val changed: Task = task.edit(TaskTitle("Statik des Dachs prüfen"), task.description, task.dueDate, edited)

    assertThat(changed.complete(completed).edited).isEqualTo(edited)
    assertThat(changed.complete(completed).reopen(reopened).edited).isEqualTo(edited)
  }

  @Test
  fun `an edit that changes nothing records no edit`() {
    val edited: TaskAction = TaskAction(Instant.parse("2026-12-09T10:00:00Z"), TaskExample.ProjectLead)

    assertThat(task.edit(task.title, task.description, task.dueDate, edited)).isEqualTo(task)
  }

  @Test
  fun `complete closes the task and reopen opens it again`() {
    val done: Task = task.complete(completed)

    assertThat(done.isOpen).isFalse()
    assertThat(done.reopen(reopened).isOpen).isTrue()
    assertThat(done.reopen(reopened).completed).isNull()
  }

  @Test
  fun `refuses to complete a completed task and to reopen an open one`() {
    val done: Task = task.complete(completed)

    assertFailure { done.complete(reopened) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.reopen(reopened) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `refuses a completion before the start`() {
    assertFailure { task.start(started).complete(TaskAction(Instant.parse("2026-12-08T12:00:00Z"), TaskExample.Planner)) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `refuses a reopening before the completion and a completion before the reopening`() {
    val done: Task = task.complete(completed)

    assertFailure { done.reopen(started) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { done.reopen(reopened).complete(completed) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `a second completion keeps the latest reopening`() {
    val completedAgain: TaskAction = TaskAction(Instant.parse("2026-12-12T09:00:00Z"), TaskExample.Planner)

    val doneAgain: Task = task.complete(completed).reopen(reopened).complete(completedAgain)

    assertThat(doneAgain.completed).isEqualTo(completedAgain)
    assertThat(doneAgain.reopened).isEqualTo(reopened)
  }

  @Test
  fun `refuses to start a started task and a completed one`() {
    assertFailure { task.start(started).start(completed) }.isInstanceOf<IllegalArgumentException>()
    assertFailure { task.complete(started).start(completed) }.isInstanceOf<IllegalArgumentException>()
  }

  @Test
  fun `complete leaves the start empty without one and reopen keeps the start`() {
    assertThat(task.complete(completed).started).isNull()
    val reopenedTask: Task = task.start(started).complete(completed).reopen(reopened)
    assertThat(reopenedTask.started).isEqualTo(started)
    assertThat(reopenedTask.isStarted).isTrue()
    assertThat(reopenedTask.isOpen).isTrue()
    assertThat(reopenedTask.status).isEqualTo(TaskStatus.InProgress)
  }

  @Test
  fun `status is open without assignment and start and completion`() {
    assertThat(task.copy(assignment = null).status).isEqualTo(TaskStatus.Open)
  }

  @Test
  fun `status is assigned for an assigned task before its start`() {
    assertThat(task.status).isEqualTo(TaskStatus.Assigned)
  }

  @Test
  fun `status is in progress for a started task with and without assignee`() {
    assertThat(task.start(started).status).isEqualTo(TaskStatus.InProgress)
    assertThat(task.copy(assignment = null).start(started).status).isEqualTo(TaskStatus.InProgress)
  }

  @Test
  fun `status is completed for a completed task with and without start`() {
    assertThat(task.complete(completed).status).isEqualTo(TaskStatus.Completed)
    assertThat(task.start(started).complete(completed).status).isEqualTo(TaskStatus.Completed)
  }

  @Test
  fun `refuses a blank title and one above the maximum length`() {
    assertFailure { TaskTitle(" ") }.isInstanceOf<IllegalArgumentException>()
    assertFailure { TaskTitle("a".repeat(TaskTitle.MaxLength + 1)) }.isInstanceOf<IllegalArgumentException>()
    assertThat(runCatching { TaskTitle("a".repeat(TaskTitle.MaxLength)) }.isSuccess).isTrue()
  }
}
