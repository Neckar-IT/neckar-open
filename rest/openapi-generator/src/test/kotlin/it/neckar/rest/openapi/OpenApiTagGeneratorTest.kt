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

import assertk.assertThat
import assertk.assertions.isEqualTo
import it.neckar.open.http.UrlPathSegment
import it.neckar.open.http.UrlPathSegments
import org.junit.jupiter.api.Test

class OpenApiTagGeneratorTest {
  @Test
  fun `the tag is the first segment behind the API prefix, even when it repeats a prefix segment`() {
    val tag = OpenApiTagGenerator.generateTag(UrlPathSegments.parse("/api/events/events/events"), listOf(UrlPathSegment.Segment("api"), UrlPathSegment.Segment("events")))

    assertThat(tag?.name).isEqualTo("events")
  }

  @Test
  fun `the tag of a path beside the API prefix is its first segment behind api`() {
    val tag = OpenApiTagGenerator.generateTag(UrlPathSegments.parse("/api/notification/pipeline-lines"), listOf(UrlPathSegment.Segment("api"), UrlPathSegment.Segment("events")))

    assertThat(tag?.name).isEqualTo("notification")
  }
}
