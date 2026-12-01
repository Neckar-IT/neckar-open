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
import assertk.assertions.contains
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import dev.detekt.api.Finding
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileForTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.name
import kotlin.io.path.writeText

class ForbiddenCallInScopeTest {

  @TempDir
  lateinit var sourceRoot: Path

  /** A source file below [sourceRoot] at the directory of its package. */
  private class Source(val packageName: String, val fileName: String, val content: String)

  /** A finding with the name of the file it sits in. */
  private data class Reported(val fileName: String, val line: Int, val message: String) {
    override fun toString(): String = "$fileName:$line $message"
  }

  private fun scope(
    description: String = "Phase 1 applies no Phase-2 rule",
    declarations: List<String> = emptyList(),
    packages: List<String> = emptyList(),
    files: List<String> = emptyList(),
    followCalls: Boolean = true,
    forbidden: List<String>,
    exceptDeclarations: List<String> = emptyList(),
    exceptFiles: List<String> = emptyList(),
    exceptDeclaringFile: Boolean = false,
    forbiddenWriters: Map<String, List<String>>? = null,
    forbidSuspendFunctions: Boolean = false,
  ): ForbiddenCallInScope = ForbiddenCallInScope(
    TestConfig(
      "scopes" to mapOf(
        "boundary" to buildMap {
          put("description", description)
          put("declarations", declarations)
          put("packages", packages)
          put("files", files)
          put("followCalls", followCalls)
          put("forbidden", forbidden)
          put("exceptDeclarations", exceptDeclarations)
          put("exceptFiles", exceptFiles)
          put("exceptDeclaringFile", exceptDeclaringFile)
          forbiddenWriters?.let { put("forbiddenWriters", it) }
          put("forbidSuspendFunctions", forbidSuspendFunctions)
        },
      ),
    ),
  )

  /** Writes every source below [sourceRoot], then lints each file on its own, as a Detekt run does. */
  private fun ForbiddenCallInScope.lintModule(vararg sources: Source): List<Reported> {
    val paths: List<Path> = sources.map { source ->
      val directory: Path = sourceRoot.resolve(source.packageName.replace('.', '/')).createDirectories()
      directory.resolve(source.fileName).also { it.writeText(source.content.trimIndent()) }
    }
    return paths.flatMap { path ->
      lint(compileForTest(path)).map { it.reported(path.name) }
    }
  }

  private fun Finding.reported(fileName: String): Reported = Reported(fileName, entity.location.source.line, message)

  private val targetBranch = Source(
    "com.example.rules",
    "TargetBranch.kt",
    """
    package com.example.rules

    sealed interface TargetBranch {
      companion object {
        fun isProtected(branch: String): Boolean = branch == "main"
      }
    }
    """,
  )

  private val queueBranches = Source(
    "com.example.rules",
    "QueueBranches.kt",
    """
    package com.example.rules

    class QueueBranches private constructor(private val branches: List<String>) {
      fun queueBranchOf(branch: String): String {
        return if (TargetBranch.isProtected(branch)) branch else branches.first()
      }

      companion object {
        fun of(branches: List<String>): QueueBranches = QueueBranches(branches)
      }
    }
    """,
  )

  private val jobClassification = Source(
    "com.example.rules",
    "JobClassification.kt",
    """
    package com.example.rules

    enum class JobClass { Merge, Other }

    object JobClassification {
      fun classify(name: String): JobClass = if (name == "merge") JobClass.Merge else JobClass.Other
    }
    """,
  )

  private val phaseOneForbidden: List<String> = listOf(
    "com.example.rules.TargetBranch.Companion.isProtected",
    "com.example.rules.JobClassification",
    "com.example.rules.JobClass",
    "kotlin.collections.sort*",
    "kotlin.comparisons.compareBy*",
  )

  private val phaseOne: ForbiddenCallInScope = scope(
    declarations = listOf("com.example.collect.RunnerSupport", "com.example.collect.MergeRequestSupport.enrich"),
    forbidden = phaseOneForbidden,
  )

  @Test
  fun `reports a stdlib sort in a member of a scope class with file and line`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        data class Job(val id: Int)

        class RunnerSupport {
          fun overview(activeJobs: List<Job>): List<Job> {
            return activeJobs.sortedWith(compareBy { it.id })
          }
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 7, "Phase 1 applies no Phase-2 rule: `sortedWith` reached via RunnerSupport.overview"),
      Reported("RunnerSupport.kt", 7, "Phase 1 applies no Phase-2 rule: `compareBy` reached via RunnerSupport.overview"),
    )
  }

  @Test
  fun `a comment and a string literal naming a sort report nothing`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          // GitLab returns the jobs sorted by id; sortedWith is Phase 2's.
          fun overview(): String = "sorted"
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports a rule in a function the scope reaches through a typed receiver, naming the call path`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      queueBranches,
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.QueueBranches

        class MergeRequestSupport {
          fun enrich(cache: Map<String, QueueBranches>): String {
            val queueBranches: QueueBranches = requireNotNull(cache["main"])
            return queueBranches.queueBranchOf("feature")
          }
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported(
        "QueueBranches.kt",
        5,
        "Phase 1 applies no Phase-2 rule: `TargetBranch.isProtected` reached via MergeRequestSupport.enrich → QueueBranches.queueBranchOf",
      ),
    )
  }

  @Test
  fun `follows a receiver whose type comes from the return type of its initializer`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      queueBranches,
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.QueueBranches

        class MergeRequestSupport {
          fun enrich(branches: List<String>): String {
            val queueBranches = QueueBranches.of(branches)
            return queueBranches.queueBranchOf("feature")
          }
        }
        """,
      ),
    )

    assertThat(findings.map { it.fileName }).containsExactly("QueueBranches.kt")
  }

  @Test
  fun `reports a classification behind an import alias and a reference to its type`() {
    val findings = phaseOne.lintModule(
      jobClassification,
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.JobClass
        import com.example.rules.JobClassification as Classes

        class RunnerSupport {
          fun classOf(name: String): Any = Classes.classify(name)

          fun isMerge(jobClass: JobClass): Boolean = jobClass.name == "Merge"
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 7, "Phase 1 applies no Phase-2 rule: `JobClassification` reached via RunnerSupport.classOf"),
      Reported("RunnerSupport.kt", 9, "Phase 1 applies no Phase-2 rule: `JobClass` reached via RunnerSupport.isMerge"),
    )
  }

  @Test
  fun `reports a fully qualified type and a fully qualified call`() {
    val findings = phaseOne.lintModule(
      jobClassification,
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun isMerge(jobClass: com.example.rules.JobClass): Boolean = jobClass.name == "Merge"

          fun classOf(name: String): Any = com.example.rules.JobClassification.classify(name)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 4, "Phase 1 applies no Phase-2 rule: `JobClass` reached via RunnerSupport.isMerge"),
      Reported("RunnerSupport.kt", 6, "Phase 1 applies no Phase-2 rule: `JobClassification` reached via RunnerSupport.classOf"),
    )
  }

  @Test
  fun `reports an unqualified call of a function of the same package outside the source root`() {
    val findings = scope(declarations = listOf("com.example.collect.RunnerSupport"), forbidden = listOf("com.example.collect.rank")).lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): Any = rank(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 4, "Phase 1 applies no Phase-2 rule: `rank` reached via RunnerSupport.overview"),
    )
  }

  @Test
  fun `follows a constructor call into the initializers of the class and of its superclass`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "Ranking.kt",
        """
        package com.example.collect

        open class BaseRanking(jobIds: List<Int>) {
          val oldestFirst: List<Int> = jobIds.sorted()
        }

        class Ranking(jobIds: List<Int>) : BaseRanking(jobIds) {
          val newestFirst: List<Int> = jobIds.sortedDescending()
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): Any = Ranking(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Ranking.kt", 4, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.overview → Ranking → BaseRanking"),
      Reported("Ranking.kt", 8, "Phase 1 applies no Phase-2 rule: `sortedDescending` reached via RunnerSupport.overview → Ranking"),
    )
  }

  @Test
  fun `follows a call of an interface member into its implementation`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.sink",
        "Sink.kt",
        """
        package com.example.sink

        interface Sink {
          fun publish(jobIds: List<Int>): List<Int>
        }

        class SortingSink : Sink {
          override fun publish(jobIds: List<Int>): List<Int> = jobIds.sorted()
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.sink.Sink

        class RunnerSupport(private val sink: Sink) {
          fun overview(jobIds: List<Int>): List<Int> = sink.publish(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Sink.kt", 8, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.overview → SortingSink.publish"),
    )
  }

  @Test
  fun `follows the delegation of a secondary constructor to its superclass`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "Ranking.kt",
        """
        package com.example.collect

        open class BaseRanking(jobIds: List<Int>) {
          val oldestFirst: List<Int> = jobIds.sorted()
        }

        class Ranking : BaseRanking {
          constructor(jobIds: List<Int>) : super(jobIds)
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): Any = Ranking(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Ranking.kt", 4, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.overview → Ranking → BaseRanking"),
    )
  }

  @Test
  fun `follows a call on an object into a function it inherits`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.rules",
        "Planner.kt",
        """
        package com.example.rules

        abstract class BasePlanner {
          fun plan(jobIds: List<Int>): List<Int> = jobIds.sorted()
        }

        object Planner : BasePlanner()
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.Planner

        class RunnerSupport {
          fun overview(jobIds: List<Int>): List<Int> = Planner.plan(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Planner.kt", 4, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.overview → BasePlanner.plan"),
    )
  }

  @Test
  fun `follows a property read into its getter`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      Source(
        "com.example.rules",
        "ProtectedBranches.kt",
        """
        package com.example.rules

        class ProtectedBranches(private val branches: List<String>) {
          val protectedOnes: List<String>
            get() = branches.filter { TargetBranch.isProtected(it) }
        }
        """,
      ),
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.ProtectedBranches

        class MergeRequestSupport {
          fun enrich(branches: ProtectedBranches): List<String> = branches.protectedOnes
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported(
        "ProtectedBranches.kt",
        5,
        "Phase 1 applies no Phase-2 rule: `TargetBranch.isProtected` reached via MergeRequestSupport.enrich → ProtectedBranches.protectedOnes",
      ),
    )
  }

  @Test
  fun `follows a call on an enum constant into the enum class and a nested class inherited from a superclass`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.rules",
        "Stage.kt",
        """
        package com.example.rules

        enum class Stage {
          Merge;

          fun ordered(jobIds: List<Int>): List<Int> = jobIds.sorted()
        }

        open class BaseSupport {
          class Ranking(jobIds: List<Int>) {
            val newestFirst: List<Int> = jobIds.sortedDescending()
          }
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.BaseSupport
        import com.example.rules.Stage

        class RunnerSupport : BaseSupport() {
          fun overview(jobIds: List<Int>): Any = Stage.Merge.ordered(jobIds)

          fun ranking(jobIds: List<Int>): Any = Ranking(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Stage.kt", 6, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.overview → Stage.ordered"),
      Reported("Stage.kt", 11, "Phase 1 applies no Phase-2 rule: `sortedDescending` reached via RunnerSupport.ranking → BaseSupport.Ranking"),
    )
  }

  @Test
  fun `resolves a parameter captured by an anonymous object`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      queueBranches,
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.QueueBranches

        class MergeRequestSupport {
          fun enrich(queueBranches: QueueBranches): Runnable = object : Runnable {
            override fun run() {
              queueBranches.queueBranchOf("feature")
            }
          }
        }
        """,
      ),
    )

    assertThat(findings.map { it.fileName }).containsExactly("QueueBranches.kt")
  }

  @Test
  fun `a function of the source root named like a stdlib sort reports nothing at its call`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class Job(val id: Int, val sortOrder: Int) {
          fun sortKey(): Int = id
        }

        fun List<Job>.sortByPriority(): List<Job> = this

        class RunnerSupport(private val sortRank: (Job) -> Int) {
          fun overview(jobs: List<Job>): Any = jobs.sortByPriority().map { it.sortKey() }

          fun orders(jobs: List<Job>): Any = jobs.map(Job::sortOrder) + jobs.map { sortRank(it) }
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports a call imported from two packages under one name`() {
    val findings = scope(declarations = listOf("com.example.collect.RunnerSupport"), forbidden = listOf("com.example.a.rank")).lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.a.rank
        import com.example.b.rank

        class RunnerSupport {
          fun overview(jobIds: List<Int>): Any = rank(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 7, "Phase 1 applies no Phase-2 rule: `rank` reached via RunnerSupport.overview"),
    )
  }

  @Test
  fun `reports a forbidden class once when its nested class names it as qualifier`() {
    val findings = scope(declarations = listOf("com.example.collect.RunnerSupport"), forbidden = listOf("com.example.rules.TargetBranch")).lintModule(
      targetBranch,
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.TargetBranch

        class RunnerSupport {
          fun overview(): TargetBranch.Companion? = null
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 6, "Phase 1 applies no Phase-2 rule: `TargetBranch` reached via RunnerSupport.overview"),
    )
  }

  @Test
  fun `a supertype that names a nested class of its own subclass terminates`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport : Base() {
          open class Inner : Foo()
        }

        open class Base : RunnerSupport.Inner()
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `follows a call on super and an override in an enum entry`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.rules",
        "Stages.kt",
        """
        package com.example.rules

        open class BasePublisher {
          open fun publish(jobIds: List<Int>): List<Int> = jobIds.sorted()
        }

        enum class Order {
          Newest {
            override fun apply(jobIds: List<Int>): List<Int> = jobIds.sortedDescending()
          };

          abstract fun apply(jobIds: List<Int>): List<Int>
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.BasePublisher
        import com.example.rules.Order

        class RunnerSupport : BasePublisher() {
          override fun publish(jobIds: List<Int>): List<Int> = super.publish(jobIds)

          fun ordered(order: Order, jobIds: List<Int>): List<Int> = order.apply(jobIds)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Stages.kt", 4, "Phase 1 applies no Phase-2 rule: `sorted` reached via RunnerSupport.publish → BasePublisher.publish"),
      Reported("Stages.kt", 9, "Phase 1 applies no Phase-2 rule: `sortedDescending` reached via RunnerSupport.ordered → Order.Newest.apply"),
    )
  }

  @Test
  fun `reports a static call and a companion call on a class outside the source root`() {
    val findings = scope(
      declarations = listOf("com.example.collect.RunnerSupport"),
      forbidden = listOf("java.time.Instant.now", "com.example.api.TargetBranch.Companion.isProtected"),
    ).lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.api.TargetBranch
        import java.time.Instant

        class RunnerSupport {
          fun collectedAt(): Any = Instant.now()

          fun isProtected(branch: String): Boolean = TargetBranch.isProtected(branch)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 7, "Phase 1 applies no Phase-2 rule: `Instant.now` reached via RunnerSupport.collectedAt"),
      Reported("RunnerSupport.kt", 9, "Phase 1 applies no Phase-2 rule: `TargetBranch.isProtected` reached via RunnerSupport.isProtected"),
    )
  }

  @Test
  fun `a destructured lambda parameter shadows an inherited property`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.rules",
        "BaseSupport.kt",
        """
        package com.example.rules

        open class BaseSupport {
          val rank: List<Int>
            get() = listOf(2, 1).sorted()
        }
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.rules.BaseSupport

        class RunnerSupport : BaseSupport() {
          fun overview(ranks: Map<String, Int>): Any = ranks.map { (job, rank) -> job + rank }
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports a second forbidden call further down the same chain`() {
    val findings = scope(
      declarations = listOf("com.example.server.QueueView"),
      forbidden = listOf("com.example.planned.MergeQueuePlanner", "kotlin.collections.sort*"),
    ).lintModule(
      planner,
      Source(
        "com.example.server",
        "QueueView.kt",
        """
        package com.example.server

        import com.example.planned.MergeQueuePlanner

        class QueueView {
          fun render(iids: List<Int>): List<Int> = MergeQueuePlanner.plan(iids).sorted()
        }
        """,
      ),
    )

    assertThat(findings.map { it.message }).containsExactly(
      "Phase 1 applies no Phase-2 rule: `MergeQueuePlanner` reached via QueueView.render",
      "Phase 1 applies no Phase-2 rule: `sorted` reached via QueueView.render",
    )
  }

  @Test
  fun `a call on a receiver skips a top-level function of the same name without a receiver`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "Format.kt",
        """
        package com.example.collect

        fun format(jobIds: List<Int>): String = jobIds.sorted().joinToString()
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import java.time.Instant
        import java.time.format.DateTimeFormatter

        class RunnerSupport {
          fun stamp(formatter: DateTimeFormatter, at: Instant): String = formatter.format(at)
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `the reach stops at a forbidden declaration and reports only its call`() {
    val findings = scope(
      declarations = listOf("com.example.collect.MergeRequestSupport"),
      forbidden = listOf("com.example.rules.QueueBranches", "com.example.rules.TargetBranch.Companion.isProtected"),
    ).lintModule(
      targetBranch,
      queueBranches,
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.QueueBranches

        class MergeRequestSupport {
          fun enrich(queueBranches: QueueBranches): String = queueBranches.queueBranchOf("feature")
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("MergeRequestSupport.kt", 6, "Phase 1 applies no Phase-2 rule: `QueueBranches` reached via MergeRequestSupport.enrich"),
      Reported("MergeRequestSupport.kt", 6, "Phase 1 applies no Phase-2 rule: `QueueBranches.queueBranchOf` reached via MergeRequestSupport.enrich"),
    )
  }

  @Test
  fun `a recursive local function and a helper of an anonymous object shadow package functions of the same name`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "Trees.kt",
        """
        package com.example.collect

        fun sortSubtree(node: Node): List<Int> = listOf(node.id).sorted()

        fun sortKeyOf(node: Node): Int = listOf(node.id).sorted().first()
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class Node(val id: Int, val children: List<Node>)

        class RunnerSupport {
          fun overview(root: Node): List<Int> {
            fun sortSubtree(node: Node): List<Int> = listOf(node.id) + node.children.flatMap { sortSubtree(it) }
            return sortSubtree(root)
          }

          fun ids(root: Node): Iterator<Int> = object : Iterator<Int> {
            fun sortKeyOf(node: Node): Int = node.id

            override fun hasNext(): Boolean = false

            override fun next(): Int = sortKeyOf(root)
          }
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `an extension function sees no companion member of its receiver`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      Source(
        "com.example.collect",
        "Labels.kt",
        """
        package com.example.collect

        import com.example.rules.TargetBranch

        class RunnerSupport {
          fun label(branch: TargetBranch): String = branch.label()
        }

        private fun isProtected(name: String): Boolean = name.startsWith("release/")

        fun TargetBranch.label(): String = if (isProtected(toString())) "protected" else "open"
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports a callable reference to a forbidden property and a comparator type and call`() {
    val findings = scope(
      declarations = listOf("com.example.collect.RunnerSupport"),
      forbidden = listOf("com.example.collect.Job.sortOrder", "kotlin.Comparator"),
    ).lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class Job(val sortOrder: Int)

        class RunnerSupport {
          fun orders(jobs: List<Job>): List<Int> = jobs.map(Job::sortOrder)

          fun byId(): Comparator<Int> = Comparator { a, b -> a - b }
        }
        """,
      ),
    )

    assertThat(findings.map { it.toString() }).containsExactly(
      "RunnerSupport.kt:6 Phase 1 applies no Phase-2 rule: `Job.sortOrder` reached via RunnerSupport.orders",
      "RunnerSupport.kt:8 Phase 1 applies no Phase-2 rule: `Comparator` reached via RunnerSupport.byId",
      "RunnerSupport.kt:8 Phase 1 applies no Phase-2 rule: `Comparator` reached via RunnerSupport.byId",
    )
  }

  @Test
  fun `constructing a class skips the type of a property without initializer`() {
    val findings = phaseOne.lintModule(
      jobClassification,
      Source(
        "com.example.collect",
        "Job.kt",
        """
        package com.example.collect

        import com.example.rules.JobClass
        import com.example.rules.JobClassification

        class Job(val name: String) {
          val jobClass: JobClass
            get() = JobClassification.classify(name)
        }

        class RunnerSupport {
          fun collect(name: String): Job = Job(name)
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `follows an unqualified member call inside an extension function into the receiver class`() {
    val findings = phaseOne.lintModule(
      targetBranch,
      queueBranches,
      Source(
        "com.example.collect",
        "MergeRequestSupport.kt",
        """
        package com.example.collect

        import com.example.rules.QueueBranches

        fun QueueBranches.featureBranch(): String = queueBranchOf("feature")

        class MergeRequestSupport {
          fun enrich(queueBranches: QueueBranches): String = queueBranches.featureBranch()
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported(
        "QueueBranches.kt",
        5,
        "Phase 1 applies no Phase-2 rule: `TargetBranch.isProtected` reached via MergeRequestSupport.enrich → featureBranch → QueueBranches.queueBranchOf",
      ),
    )
  }

  @Test
  fun `a call on a receiver to a local extension or a parameter shadows a package extension of the same name`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "Keys.kt",
        """
        package com.example.collect

        fun List<Job>.sortKeys(): List<Int> = map { it.id }.sorted()
        """,
      ),
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class Job(val id: Int)

        class RunnerSupport {
          fun overview(jobs: List<Job>): List<Int> {
            fun List<Job>.sortKeys(): List<Int> = map { it.id }
            return jobs.sortKeys()
          }

          fun render(jobs: List<Job>, sortKey: Job.() -> Int): List<Int> = jobs.map { it.sortKey() }
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `a private function of another file with the same name is not reached`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): String = render(jobIds)
        }

        private fun render(jobIds: List<Int>): String = jobIds.joinToString()
        """,
      ),
      Source(
        "com.example.collect",
        "QueueView.kt",
        """
        package com.example.collect

        private fun render(jobIds: List<Int>): String = jobIds.sorted().joinToString()
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `a member of a local class called from outside it reports nothing`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): List<Int> {
            class Row(val id: Int) {
              fun sortKey(): Int = id
            }
            return jobIds.map { Row(it) }.map { it.sortKey() }
          }
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `a class sees no companion member of an interface it implements`() {
    val findings = scope(declarations = listOf("com.example.collect.RunnerSupport"), forbidden = listOf("com.example.rules.Branch.Companion.isProtected")).lintModule(
      Source(
        "com.example.rules",
        "Branch.kt",
        """
        package com.example.rules

        interface Branch {
          companion object {
            fun isProtected(name: String): Boolean = name == "main"
          }
        }
        """,
      ),
      Source(
        "com.example.collect",
        "Release.kt",
        """
        package com.example.collect

        import com.example.rules.Branch

        private fun isProtected(name: String): Boolean = name.startsWith("release/")

        class RunnerSupport(val name: String) : Branch {
          fun label(): String = if (isProtected(name)) "protected" else "open"
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `reports a member of a class outside the source root through the declared type of a constructor parameter`() {
    val findings = scope(declarations = listOf("com.example.collect.RunnerSupport"), forbidden = listOf("com.example.api.MergeRank.candidacy")).lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        import com.example.api.MergeRank

        class RunnerSupport(rank: MergeRank) {
          val candidacy: Any = rank.candidacy(3)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("RunnerSupport.kt", 6, "Phase 1 applies no Phase-2 rule: `MergeRank.candidacy` reached via RunnerSupport"),
    )
  }

  private val currentStateDerivation = Source(
    "com.example.state",
    "CurrentStateDerivation.kt",
    """
    package com.example.state

    class Snapshot(val iid: Int)

    class CurrentState(val iid: Int)

    fun Snapshot.toCurrentState(): CurrentState = CurrentState(iid)
    """,
  )

  private val phaseOneDerivesNoState: ForbiddenCallInScope = scope(
    description = "Phase 1 derives no merge request state",
    declarations = listOf("com.example.collect.Collector"),
    forbidden = listOf("com.example.state.toCurrentState"),
  )

  @Test
  fun `reports a state derivation called as an extension in the scope`() {
    val findings = phaseOneDerivesNoState.lintModule(
      currentStateDerivation,
      Source(
        "com.example.collect",
        "Collector.kt",
        """
        package com.example.collect

        import com.example.state.Snapshot
        import com.example.state.toCurrentState

        class Collector {
          fun collect(snapshot: Snapshot): Any = snapshot.toCurrentState()
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Collector.kt", 7, "Phase 1 derives no merge request state: `toCurrentState` reached via Collector.collect"),
    )
  }

  private val planner = Source(
    "com.example.planned",
    "MergeQueuePlanner.kt",
    """
    package com.example.planned

    object MergeQueuePlanner {
      fun plan(iids: List<Int>): List<Int> = iids
    }

    fun planAgain(iids: List<Int>): List<Int> = MergeQueuePlanner.plan(iids)
    """,
  )

  private val viewsPlanNothingAgain: ForbiddenCallInScope = scope(
    description = "The views plan nothing again",
    packages = listOf("com.example.server"),
    files = listOf("QuickReconciler.kt"),
    followCalls = false,
    forbidden = listOf("com.example.planned.MergeQueuePlanner"),
  )

  @Test
  fun `reports a planning call in a function and in an enum entry of a scope package`() {
    val findings = viewsPlanNothingAgain.lintModule(
      planner,
      Source(
        "com.example.server",
        "QueueView.kt",
        """
        package com.example.server

        import com.example.planned.MergeQueuePlanner

        fun queueView(iids: List<Int>): String = MergeQueuePlanner.plan(iids).joinToString()

        enum class QueueOrder(val iids: List<Int>) {
          Planned(MergeQueuePlanner.plan(listOf(2, 1))),
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("QueueView.kt", 5, "The views plan nothing again: `MergeQueuePlanner` reached via queueView"),
      Reported("QueueView.kt", 8, "The views plan nothing again: `MergeQueuePlanner` reached via QueueOrder.Planned"),
    )
  }

  @Test
  fun `reports a planning call in a scope file and skips a package that only shares the prefix`() {
    val findings = viewsPlanNothingAgain.lintModule(
      planner,
      Source(
        "com.example.quick",
        "QuickReconciler.kt",
        """
        package com.example.quick

        import com.example.planned.MergeQueuePlanner

        fun reconcile(iids: List<Int>): List<Int> = MergeQueuePlanner.plan(iids)
        """,
      ),
      Source(
        "com.example.serverless",
        "Handler.kt",
        """
        package com.example.serverless

        import com.example.planned.MergeQueuePlanner

        fun handle(iids: List<Int>): List<Int> = MergeQueuePlanner.plan(iids)
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("QuickReconciler.kt", 5, "The views plan nothing again: `MergeQueuePlanner` reached via reconcile"),
    )
  }

  @Test
  fun `without followCalls a helper outside the scope package reports nothing`() {
    val findings = viewsPlanNothingAgain.lintModule(
      planner,
      Source(
        "com.example.server",
        "QueueView.kt",
        """
        package com.example.server

        import com.example.planned.planAgain

        fun queueView(iids: List<Int>): String = planAgain(iids).joinToString()
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `a cycle in the call graph terminates`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun first(depth: Int): Int = if (depth > 0) second(depth - 1) else 0

          fun second(depth: Int): Int = first(depth).also { listOf(depth).sorted() }
        }
        """,
      ),
    )

    assertThat(findings.map { it.line }).containsExactly(6)
  }

  @Test
  fun `a suppression on a statement silences only that statement`() {
    val findings = phaseOne.lintModule(
      Source(
        "com.example.collect",
        "RunnerSupport.kt",
        """
        package com.example.collect

        class RunnerSupport {
          fun overview(jobIds: List<Int>): List<Int> {
            @Suppress("ForbiddenCallInScope") // GitLab delivers the ids unordered, the response lists them by id
            val byId = jobIds.sorted()
            return byId.sortedDescending()
          }
        }
        """,
      ),
    )

    assertThat(findings.map { it.line }).containsExactly(7)
    assertThat(findings.single().message).contains("sortedDescending")
  }

  private val mergeSupport = Source(
    "com.example.actions",
    "MergeSupport.kt",
    """
    package com.example.actions

    import com.example.api.Client

    class MergeSupport(private val client: Client) {
      fun executeMerge(iid: Int) {
        acceptMerge(iid)
      }

      fun mergeStatus(iid: Int): String = client.mergeRequests.get(iid)

      private fun acceptMerge(iid: Int) {
        client.mergeRequests.merge(iid)
      }
    }

    fun mergeTopLevel(client: Client) {
      client.mergeRequests.merge(1)
    }
    """,
  )

  private val singleRunCommand = Source(
    "com.example.server",
    "SingleRunCommand.kt",
    """
    package com.example.server

    import com.example.actions.MergeSupport
    import com.example.actions.mergeTopLevel as merge
    import com.example.api.Client

    class SingleRunCommand(private val support: MergeSupport, private val client: Client) {
      fun run() {
        support.mergeStatus(1)
        support.executeMerge(1)
        listOf(2).forEach(support::executeMerge)
        merge(client)
        com.example.command.Command(support).execute()
      }
    }
    """,
  )

  private val command = Source(
    "com.example.command",
    "Command.kt",
    """
    package com.example.command

    import com.example.actions.MergeSupport

    class Command(private val support: MergeSupport) {
      fun execute() = support.executeMerge(1)
    }
    """,
  )

  private fun writeBoundary(except: List<String> = emptyList()): ForbiddenCallInScope = scope(
    description = "Only a command writes",
    packages = listOf("com.example"),
    exceptFiles = listOf("Command.kt"),
    exceptDeclaringFile = true,
    followCalls = false,
    forbidden = emptyList(),
    forbiddenWriters = mapOf(
      "packages" to listOf("com.example.actions"),
      "calls" to listOf("com.example.api.Client.mergeRequests.merge"),
      "except" to except,
    ),
  )

  @Test
  fun `reports a call of a writer outside the excepted files, and no function outside the writer packages`() {
    val findings = writeBoundary().lintModule(mergeSupport, singleRunCommand, command)

    assertThat(findings).containsExactly(
      Reported(
        "SingleRunCommand.kt",
        10,
        "Only a command writes: `MergeSupport.executeMerge` writes via `Client.mergeRequests.merge`, reached via SingleRunCommand.run",
      ),
      Reported(
        "SingleRunCommand.kt",
        11,
        "Only a command writes: `MergeSupport.executeMerge` writes via `Client.mergeRequests.merge`, reached via SingleRunCommand.run",
      ),
      Reported("SingleRunCommand.kt", 12, "Only a command writes: `mergeTopLevel` writes via `Client.mergeRequests.merge`, reached via SingleRunCommand.run"),
    )
  }

  @Test
  fun `the followed calls stop at a writer and report its call`() {
    val findings = scope(
      description = "Only a command writes",
      declarations = listOf("com.example.collect.Collector"),
      forbidden = emptyList(),
      forbiddenWriters = mapOf(
        "packages" to listOf("com.example.actions"),
        "calls" to listOf("com.example.api.Client.mergeRequests.merge"),
      ),
    ).lintModule(
      mergeSupport,
      Source(
        "com.example.collect",
        "Collector.kt",
        """
        package com.example.collect

        import com.example.actions.MergeSupport

        class Collector(private val support: MergeSupport) {
          fun collect(): Unit = support.executeMerge(1)
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Collector.kt", 6, "Only a command writes: `MergeSupport.executeMerge` writes via `Client.mergeRequests.merge`, reached via Collector.collect"),
    )
  }

  @Test
  fun `a writer reaches its write call through a helper outside the writer packages`() {
    val findings = writeBoundary().lintModule(
      Source(
        "com.example.actions",
        "LabelSupport.kt",
        """
        package com.example.actions

        import com.example.api.Client
        import com.example.util.mergeFirst

        class LabelSupport(private val client: Client) {
          fun synchronize(): Unit = mergeFirst(client)
        }
        """,
      ),
      Source(
        "com.example.util",
        "Merges.kt",
        """
        package com.example.util

        import com.example.api.Client

        fun mergeFirst(client: Client): Unit = client.mergeRequests.merge(1)
        """,
      ),
      Source(
        "com.example.server",
        "Startup.kt",
        """
        package com.example.server

        import com.example.actions.LabelSupport

        class Startup(private val support: LabelSupport) {
          fun start(): Unit = support.synchronize()
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Startup.kt", 6, "Only a command writes: `LabelSupport.synchronize` writes via `Client.mergeRequests.merge`, reached via Startup.start"),
    )
  }

  @Test
  fun `a member of a member of a class in the source root resolves no member chain`() {
    val findings = scope(
      packages = listOf("com.example.actions"),
      followCalls = false,
      forbidden = listOf("com.example.actions.Local.mergeRequests.merge"),
    ).lintModule(
      Source(
        "com.example.actions",
        "Local.kt",
        """
        package com.example.actions

        class Local {
          val mergeRequests = build()

          fun mergeFirst() = mergeRequests.merge(1)
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `an excepted writer is no forbidden name`() {
    val findings = writeBoundary(except = listOf("com.example.actions.MergeSupport.executeMerge")).lintModule(mergeSupport, singleRunCommand, command)

    assertThat(findings.map { it.line }).containsExactly(12)
  }

  @Test
  fun `an excepted declaration leaves the scope while its sibling stays`() {
    val findings = scope(
      description = "Only the CLI defaults to a mode",
      packages = listOf("com.example.server"),
      exceptDeclarations = listOf("com.example.server.Cli.mode"),
      followCalls = false,
      forbidden = listOf("com.example.api.Mode.DryRun"),
    ).lintModule(
      Source(
        "com.example.server",
        "Cli.kt",
        """
        package com.example.server

        import com.example.api.Mode
        import com.example.api.Mode.DryRun

        class Cli {
          val mode: Mode by lazy { Mode.DryRun }

          fun reset(): Mode = DryRun
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(Reported("Cli.kt", 9, "Only the CLI defaults to a mode: `Mode.DryRun` reached via Cli.reset"))
  }

  @Test
  fun `reports a suspend function of the scope and the forbidden type it names`() {
    val findings = scope(
      description = "The follow-ups reach for no GitLab access",
      declarations = listOf("com.example.command.FollowUps"),
      followCalls = false,
      forbidden = listOf("com.example.actions.GitlabAccess"),
      forbidSuspendFunctions = true,
    ).lintModule(
      Source(
        "com.example.command",
        "FollowUps.kt",
        """
        package com.example.command

        import com.example.actions.GitlabAccess

        object FollowUps {
          suspend fun follow(): Int = 1

          fun of(access: GitlabAccess): Int = 2
        }

        class Executor {
          suspend fun execute(): Int = FollowUps.follow()
        }
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("FollowUps.kt", 6, "The follow-ups reach for no GitLab access: `FollowUps.follow` is a suspend function"),
      Reported("FollowUps.kt", 8, "The follow-ups reach for no GitLab access: `GitlabAccess` reached via FollowUps.of"),
    )
  }

  @Test
  fun `a suspend function of a scope without forbidSuspendFunctions reports nothing`() {
    val findings = scope(declarations = listOf("com.example.command.FollowUps"), followCalls = false, forbidden = emptyList()).lintModule(
      Source(
        "com.example.command",
        "FollowUps.kt",
        """
        package com.example.command

        object FollowUps {
          suspend fun follow(): Int = 1
        }
        """,
      ),
    )

    assertThat(findings).isEmpty()
  }

  @Test
  fun `an excepted declaration and an excepted file leave the calls the scope follows`() {
    val findings = scope(
      declarations = listOf("com.example.collect.Collector.collect"),
      exceptDeclarations = listOf("com.example.collect.Collector.audit"),
      exceptFiles = listOf("Trace.kt"),
      forbidden = listOf("com.example.rules.Rules.decide"),
    ).lintModule(
      Source(
        "com.example.collect",
        "Collector.kt",
        """
        package com.example.collect

        import com.example.rules.Rules

        class Collector {
          fun collect() {
            audit()
            traceAll()
            report()
          }

          private fun audit(): Int = Rules.decide()

          private fun report(): Int = Rules.decide()
        }
        """,
      ),
      Source(
        "com.example.collect",
        "Trace.kt",
        """
        package com.example.collect

        import com.example.rules.Rules

        fun traceAll(): Int = Rules.decide()
        """,
      ),
    )

    assertThat(findings).containsExactly(
      Reported("Collector.kt", 14, "Phase 1 applies no Phase-2 rule: `Rules.decide` reached via Collector.collect → Collector.report"),
    )
  }
}
