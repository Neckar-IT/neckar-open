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
import it.neckar.open.user.UserId
import kotlin.time.Instant
import kotlin.uuid.Uuid

object TaskExample {
  val Planner: UserId = UserId(Uuid.parse("5b0e7d4c-2f61-4a8e-9c3d-1e8f7a6b5c40"))

  val ProjectLead: UserId = UserId(Uuid.parse("9d2c4e6f-8a1b-4c3d-b5e7-0f1a2b3c4d5e"))

  /** An assigned, open task on a PV project configuration that the customer accepted. */
  val CheckStatics: Task = Task(
    id = Task.Id(Uuid.parse("8f1c2a4e-6b1d-4c39-9a57-2d0e5b7f3c11")),
    title = TaskTitle("Statik prüfen"),
    description = "Statik des Dachs vor der Montage prüfen.",
    references = listOf(
      TaskReference(
        root = TaskReference.Root(TaskReference.EntityType("PvProjectConfiguration"), TaskReference.EntityId("3b9d0f62-1e47-4a8c-b5d3-7c2e91a04f58")),
        state = LifecycleStateReference(LifecycleStateReference.Axis("status"), LifecycleStateReference.State("Accepted")),
      ),
    ),
    created = TaskAction(Instant.parse("2026-12-08T09:15:00Z"), ProjectLead),
    dueDate = LocalDate(2026, 12, 15),
    assignment = TaskAssignment(Planner, TaskAction(Instant.parse("2026-12-08T09:20:00Z"), ProjectLead)),
    started = null,
    completed = null,
    reopened = null,
    edited = null,
  )
}
