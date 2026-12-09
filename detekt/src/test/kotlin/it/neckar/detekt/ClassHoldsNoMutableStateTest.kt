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
package it.neckar.detekt

import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import dev.detekt.test.TestConfig
import dev.detekt.test.lintWithContext
import dev.detekt.test.utils.createEnvironment
import org.junit.jupiter.api.Test

class ClassHoldsNoMutableStateTest {

  private val environment = createEnvironment()

  private val rule = ClassHoldsNoMutableState(
    TestConfig(
      "classes" to listOf("com.example.Run"),
      "allowedProperties" to listOf("com.example.Run.mergedCache"),
    ),
  )

  @Test
  fun `flags a var and a val of a mutable collection or an atomic reference in a configured class`() {
    val findings = rule.lintWithContext(
      environment,
      """
      package com.example

      import java.util.concurrent.ConcurrentHashMap
      import java.util.concurrent.atomic.AtomicLong

      class Run(var retries: Int, val name: String, val pending: MutableSet<Long>, seeds: MutableList<Int>) {
        private var preempted: List<Long> = emptyList()
        private val failures: MutableList<String> = mutableListOf()
        private val byId = ConcurrentHashMap<Long, String>()
        private val counter = AtomicLong()
        private val limits: List<Int> = listOf(1, 2)
        private var mergedCache: Map<Long, String> = emptyMap()
        private val slots: Array<String> = arrayOf()
        private val ids: LongArray = LongArray(2)
        private val state: kotlinx.coroutines.flow.MutableStateFlow<Int>? = null

        companion object {
          private const val Limit: Int = 3
          private var started: Boolean = false
        }
      }
      """.trimIndent(),
    )

    assertThat(findings.map { it.message.substringBefore(" is ") })
      .containsExactlyInAnyOrder("com.example.Run.retries", "com.example.Run.pending", "com.example.Run.preempted", "com.example.Run.failures", "com.example.Run.byId", "com.example.Run.counter", "com.example.Run.slots", "com.example.Run.ids", "com.example.Run.state", "com.example.Run.Companion.started")
  }

  @Test
  fun `flags the state of a configured object, of a nested object once, of the file and of the other mutable containers`() {
    val classes = listOf("com.example.Registry", "com.example.Run", "com.example.Run.Memory")
    val findings = ClassHoldsNoMutableState(TestConfig("classes" to classes)).lintWithContext(
      environment,
      """
      package com.example

      import kotlinx.coroutines.channels.Channel

      private var lastRun: Long = 0

      object Registry {
        private var last: Int = 0
      }

      class Run {
        private val local: ThreadLocal<String> = ThreadLocal()
        private val text: StringBuilder = StringBuilder()
        private val events: Channel<Int> = Channel()

        private object Memory {
          var seen: Int = 0
        }
      }
      """.trimIndent(),
    )

    assertThat(findings.map { it.message.substringBefore(" is ") })
      .containsExactlyInAnyOrder("com.example.Registry.last", "com.example.lastRun", "com.example.Run.local", "com.example.Run.text", "com.example.Run.events", "com.example.Run.Memory.seen")
  }

  @Test
  fun `a class outside the configuration keeps its state`() {
    val findings = rule.lintWithContext(
      environment,
      """
      package com.example

      private var lastRun: Long = 0

      class Other {
        private var preempted: List<Long> = emptyList()
      }
      """.trimIndent(),
    )

    assertThat(findings).isEmpty()
  }
}
