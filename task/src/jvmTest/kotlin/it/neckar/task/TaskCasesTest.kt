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
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.resources.getResourceSafe
import it.neckar.task.rest.messages.TrimmedTaskTitleSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.time.Instant

/**
 * Holds [TrimmedTaskTitleSerializer], [TaskReference.toString], [Task.start], [Task.complete] and [Task.edit] to the conformance corpora `TaskTitle.cases.json`,
 * `TaskReference.cases.json` and `TaskActions.cases.json`, which the Vitest of `@neckar-hub/typescript-react-ui/task` reads as well.
 */
class TaskCasesTest {
  @TestFactory
  fun `TrimmedTaskTitleSerializer decides every conformance case`(): List<DynamicTest> {
    val corpus: TitleCorpus = JsonFormat.Wire.decodeFromString(javaClass.getResourceSafe("/TaskTitle.cases.json").readText())
    return corpus.cases.map { case ->
      DynamicTest.dynamicTest("\"${case.input.take(20)}\" (${case.input.length}) titleLength=${case.title?.length}") {
        val json: String = JsonFormat.Wire.encodeToString(String.serializer(), case.input)
        if (case.title != null) {
          assertThat(JsonFormat.Wire.decodeFromString(TrimmedTaskTitleSerializer, json)).isEqualTo(TaskTitle(case.title))
        } else {
          assertFailure { JsonFormat.Wire.decodeFromString(TrimmedTaskTitleSerializer, json) }.isInstanceOf(IllegalArgumentException::class)
        }
      }
    }
  }

  @TestFactory
  fun `TaskReference writes every conformance case as its line`(): List<DynamicTest> {
    val corpus: ReferenceCorpus = JsonFormat.Wire.decodeFromString(javaClass.getResourceSafe("/TaskReference.cases.json").readText())
    return corpus.cases.map { case ->
      DynamicTest.dynamicTest(case.line) {
        assertThat(case.reference.toString()).isEqualTo(case.line)
      }
    }
  }

  @TestFactory
  fun `Task starts, completes and edits in exactly the statuses of the conformance cases`(): List<DynamicTest> {
    val corpus: ActionsCorpus = JsonFormat.Wire.decodeFromString(javaClass.getResourceSafe("/TaskActions.cases.json").readText())
    return corpus.cases.map { case ->
      DynamicTest.dynamicTest("${case.status} start=${case.start} complete=${case.complete} edit=${case.edit}") {
        val task = taskIn(case.status)
        assertThat(task.status).isEqualTo(case.status)
        if (case.start) {
          assertThat(task.start(later).status).isEqualTo(TaskStatus.InProgress)
        } else {
          assertFailure { task.start(later) }.isInstanceOf(IllegalArgumentException::class)
        }
        if (case.complete) {
          assertThat(task.complete(later).status).isEqualTo(TaskStatus.Completed)
        } else {
          assertFailure { task.complete(later) }.isInstanceOf(IllegalArgumentException::class)
        }
        if (case.edit) {
          assertThat(task.edit(TaskTitle("Statik des Dachs prüfen"), task.description, task.dueDate, later).edited).isEqualTo(later)
        } else {
          // At its completion, so only the open-task check refuses the edit, not the timing check of the completion.
          assertFailure { task.edit(task.title, task.description, task.dueDate, task.completed ?: later) }.isInstanceOf(IllegalArgumentException::class)
        }
      }
    }
  }

  private val later: TaskAction = TaskAction(Instant.parse("2026-12-31T12:00:00Z"), TaskExample.Planner)

  private fun taskIn(status: TaskStatus): Task {
    val assigned = TaskExample.CheckStatics
    val started = TaskAction(Instant.parse("2026-12-09T08:00:00Z"), TaskExample.Planner)
    return when (status) {
      TaskStatus.Open -> assigned.copy(assignment = null)
      TaskStatus.Assigned -> assigned
      TaskStatus.InProgress -> assigned.copy(started = started)
      TaskStatus.Completed -> assigned.copy(started = started, completed = TaskAction(Instant.parse("2026-12-10T16:00:00Z"), TaskExample.Planner))
    }
  }

  @Serializable
  private data class ActionsCorpus(val purpose: String, val cases: List<ActionsCase>)

  @Serializable
  private data class ActionsCase(val status: TaskStatus, val start: Boolean, val complete: Boolean, val edit: Boolean)

  @Serializable
  private data class TitleCorpus(val purpose: String, val cases: List<TitleCase>)

  @Serializable
  private data class TitleCase(val input: String, val title: String?)

  @Serializable
  private data class ReferenceCorpus(val purpose: String, val cases: List<ReferenceCase>)

  @Serializable
  private data class ReferenceCase(val reference: TaskReference, val line: String)
}
