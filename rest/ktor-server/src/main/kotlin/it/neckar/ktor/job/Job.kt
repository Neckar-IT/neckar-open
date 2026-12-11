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
package it.neckar.ktor.job

import it.neckar.rest.job.JobId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A job one caller started; it lives in the memory of the service alone.
 */
class Job<Success, Failure>(
  val id: JobId,
  val owner: JobOwner,
  /** The longest the job stays unfinished after its start, queued time included, before it ends as [JobState.TimedOut]. */
  val maxDuration: Duration,
  val createdAt: Instant,
) {
  internal val mutableState: MutableStateFlow<JobState<Success, Failure>> = MutableStateFlow(JobState.Queued)

  /** The latest state; a slow reader skips intermediate ones. */
  val state: StateFlow<JobState<Success, Failure>> = mutableState
}
