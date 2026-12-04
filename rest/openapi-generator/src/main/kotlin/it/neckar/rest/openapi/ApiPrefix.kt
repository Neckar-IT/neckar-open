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
package it.neckar.rest.openapi

import it.neckar.open.http.Url
import it.neckar.open.http.UrlPathSegment
import it.neckar.open.http.UrlPathSegments

/** The API prefix the generators skip when the caller names no base path. */
internal val DefaultApiPrefix: List<UrlPathSegment.Segment> = listOf(UrlPathSegment.Segment("api"))

/**
 * The segments of a service's API prefix, e.g. `api/events` → `[api, events]`; [OperationIdGenerator] and
 * [OpenApiTagGenerator] leave them out.
 */
internal fun Url.Relative.apiPrefixSegments(): List<UrlPathSegment.Segment> {
  return value.split("/").filter { it.isNotEmpty() }.map { UrlPathSegment.Segment(it) }
}

/**
 * The segments behind [prefix]: each leading segment equal to the next one of [prefix] is dropped once, in order. A segment
 * that repeats a prefix segment behind the prefix stays: `api/events/events/events` with the prefix `[api, events]` keeps
 * `[events, events]`.
 */
internal fun UrlPathSegments.withoutPrefix(prefix: List<UrlPathSegment.Segment>): List<UrlPathSegment> {
  var skipped = 0
  while (skipped < prefix.size && skipped < elements.size) {
    if (elements[skipped] != prefix[skipped]) {
      break
    }
    skipped++
  }
  return elements.drop(skipped)
}
