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
@file:Suppress("RETURN_VALUE_NOT_USED") // Test scope

package it.neckar.price

import assertk.*
import assertk.assertions.*
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.timeline.TimelineEntry
import it.neckar.timeline.ValueTimeline
import it.neckar.financial.currency.Money
import it.neckar.financial.currency.euroNet
import it.neckar.open.serialization.roundTrip
import it.neckar.open.time.TimeInstantExample
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.minutes

/**
 * Tests the price functions of [PriceTimeline]; the timeline operations themselves are proven by `ValueTimelineTest`.
 */
class PriceTimelineTest {
  private val priceTimeline = PriceTimeline(
    entries = listOf(
      TimelineEntry(value = 199.99.euroNet, validFrom = TimeInstantExample._2026_04_24_03_10_00_000Z),
      TimelineEntry(value = 149.99.euroNet, validFrom = TimeInstantExample._2020_05_21_15_00_41_500Z),
    )
  )

  @Test
  fun testPriceAt() {
    assertThat(priceTimeline.priceAt(TimeInstantExample._2026_04_24_03_10_00_000Z)).isEqualTo(199.99.euroNet)
    assertThat(priceTimeline.priceAt(TimeInstantExample._2020_05_21_15_00_41_500Z.plus(5.minutes))).isEqualTo(149.99.euroNet)
    assertThat(priceTimeline.priceAtOrNull(TimeInstantExample._2020_05_21_15_00_41_500Z.minus(5.minutes))).isNull()
  }

  /**
   * A price lookup that finds nothing names what the timeline covers: a timeline that was never
   * seeded reads differently from one whose entries all start later than the requested date.
   */
  @Test
  fun testPriceAtNamesWhatTheTimelineCovers() {
    assertFailure {
      priceTimeline.priceAt(TimeInstantExample._2020_05_21_15_00_41_500Z.minus(5.minutes))
    }
      .isInstanceOf(IllegalStateException::class)
      .all {
        messageContains("No price entry available")
        messageContains("the earliest entry is valid from ${TimeInstantExample._2020_05_21_15_00_41_500Z}")
      }

    assertFailure {
      ValueTimeline.empty<Money.Net>().priceAt(TimeInstantExample._2020_05_21_15_00_41_500Z)
    }
      .isInstanceOf(IllegalStateException::class)
      .messageContains("the timeline is empty")
  }

  @Test
  fun testNewestPrice() {
    assertThat(priceTimeline.newestPrice()).isEqualTo(199.99.euroNet)
    assertThat(PriceTimeline.empty<Money.Net>().newestPriceOrNull()).isNull()
  }

  @Test
  fun testJsonRealistic() {
    roundTrip(priceTimeline, encoder = JsonFormat.WithDefaultsPretty) {
      //language=JSON
      """
        {
          "entries" : [ {
            "value" : 19999,
            "validFrom" : "2026-04-24T03:10:00Z"
          }, {
            "value" : 14999,
            "validFrom" : "2020-05-21T15:00:41.500Z"
          } ]
        }
      """.trimIndent()
    }
  }
}
