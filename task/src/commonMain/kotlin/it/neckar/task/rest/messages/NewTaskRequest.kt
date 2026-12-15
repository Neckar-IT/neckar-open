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

import it.neckar.open.unit.number.Positive
import it.neckar.open.unit.other.B
import it.neckar.rest.RestRequest
import it.neckar.task.Task
import it.neckar.task.TaskReference
import it.neckar.task.rest.views.NewTaskTemplate
import kotlinx.serialization.Serializable

/** Requests the template of a new task on [references], the `POST /new` of the task route of a product. */
@Serializable
data class NewTaskRequest(
  /** The entities and lifecycle states the page that opens the form concerns. */
  val references: List<TaskReference> = emptyList(),
) : RestRequest {
  /** A template under a new id; nothing is stored before the first [UpsertTaskRequest]. */
  fun toTemplate(): NewTaskTemplate = NewTaskTemplate(
    id = Task.Id.random(),
    title = null,
    description = null,
    dueDate = null,
    references = references,
  )

  companion object {
    /** The largest body the new route of a product accepts: a few references, with headroom. */
    val MaximumBodySize: @B @Positive Long = 16L * 1024
  }
}
