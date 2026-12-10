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

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.valueOrDefault
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/**
 * Forbids calls, type references and, if configured, `suspend` functions inside a configured scope of declarations.
 * Which scopes, and what each forbids, is configured per project; the rule itself carries no product knowledge.
 *
 * ```yaml
 * neckar-rules:
 *   ForbiddenCallInScope:
 *     active: true
 *     scopes:
 *       phaseOneAppliesNoRule:
 *         description: "Phase 1 applies no Phase-2 rule"
 *         declarations: ["com.example.Collector", "com.example.Run.collect"]
 *         packages: ["com.example.server"]
 *         files: ["QuickReconciler.kt"]
 *         followCalls: true
 *         forbidden: ["com.example.rules.TargetBranch.Companion.isProtected", "kotlin.collections.sort*"]
 *       onlyACommandWrites:
 *         description: "Only a command writes"
 *         packages: ["com.example"]
 *         exceptFiles: ["Command.kt"]
 *         exceptDeclaringFile: true
 *         forbiddenWriters:
 *           packages: ["com.example.actions"]
 *           calls: ["com.example.api.Client.labels.create"]
 *           except: ["com.example.actions.AvatarSupport.updateBotAvatar"]
 *       followUpsSuspendNowhere:
 *         declarations: ["com.example.FollowUps"]
 *         forbidSuspendFunctions: true
 * ```
 *
 * - `declarations`: a function, or a class with all its members, its companion and its nested classes.
 * - `packages`, `files`: every declaration of a file in the package (matched by segment) or with the file name.
 * - `exceptDeclarations`, `exceptFiles`: declarations and file names removed from the scope, also from the calls it follows.
 * - `followCalls`: every function, constructor and property accessor of the source root that a scope declaration calls or
 *   reads, transitively, belongs to the scope. A call reaches every function of its name: each overload and each override
 *   in a named subtype of the declaring class. The reach stops at a forbidden declaration; the finding sits on its call.
 *   An operator call (`a[b]`, `a + b`) and an infix call are neither followed nor checked.
 * - `forbidden`: fully qualified names; a class covers its members, a trailing `*` matches a name prefix.
 * - `forbiddenWriters`: every function of the source root in `packages` whose calls reach one of `calls`,
 *   through every function, initializer and property of the source root it calls or reads, is forbidden too; `except` removes
 *   a function from that set.
 * - `exceptDeclaringFile`: a forbidden declaration of the source root may be referenced in the file that declares it.
 * - `forbidSuspendFunctions`: a `suspend` function of the scope is a finding.
 *
 * The rule decides from the syntax tree alone: [SourceRootIndex] parses the source root of the visited file once per
 * Detekt run. A name without a member in the source root resolves through the imports, the package and the Kotlin
 * default imports, so a function outside the source root named like a stdlib function matches `kotlin.collections.sort*`.
 */
class ForbiddenCallInScope(config: Config) : Rule(
  config,
  description = "This scope must not reference the declaration. See `scopes` in the project's detekt configuration.",
) {

  private val scopes: List<CallScope> by lazy {
    val scopesConfig: Config = config.subConfig(ScopesKey)
    scopesConfig.subConfigKeys().sorted().map { name -> CallScope.of(name, scopesConfig.subConfig(name)) }
  }

  override fun visitKtFile(file: KtFile) {
    if (scopes.isEmpty()) return

    val index: SourceRootIndex = SourceRootIndex.of(file)
    val units: List<CodeUnit> = CodeUnit.collect(file, index.pathOf(file))
    val resolver = NameResolver(index)

    units.forEach { unit ->
      val callPaths: List<Pair<CallScope, List<String>>> = scopes.mapNotNull { scope -> index.reachOf(scope).callPathTo(unit.key)?.let { scope to it } }
      if (callPaths.isEmpty()) return@forEach
      val candidates: Map<KtNameReferenceExpression, List<String>> = unit.elements
        .flatMap { it.collectDescendantsOfType<KtNameReferenceExpression>() }
        .associateWith { resolver.candidatesOf(it) }
      callPaths.forEach { (scope, callPath) ->
        reportForbiddenReferences(index, unit, candidates, scope, callPath)
        if (scope.forbidSuspendFunctions) reportSuspendFunctions(unit, scope)
      }
    }
  }

  private fun reportForbiddenReferences(
    index: SourceRootIndex,
    unit: CodeUnit,
    candidates: Map<KtNameReferenceExpression, List<String>>,
    scope: CallScope,
    callPath: List<String>,
  ) {
    val matches: Map<KtNameReferenceExpression, String> = candidates
      .mapNotNull { (reference, names) -> names.firstOrNull { index.isForbidden(scope, it) }?.let { reference to it } }
      .toMap()

    matches
      .filter { (reference, forbiddenName) ->
        val qualifierMatch: String? = NameResolver.qualifierReferenceOf(reference)?.let { matches[it] }
        qualifierMatch == null || forbiddenName.isSameOrMemberOf(qualifierMatch).not()
      }
      .filter { (_, forbiddenName) -> scope.exceptDeclaringFile.not() || unit.key.path !in index.declaringPathsOf(forbiddenName) }
      .forEach { (reference, forbiddenName) ->
        val writeClause: String = index.writeCallOf(scope, forbiddenName)?.let { " writes via `${displayName(it)}`," }.orEmpty()
        report(
          Finding(
            Entity.from(reference),
            "${scope.description}: `${displayName(forbiddenName)}`$writeClause reached via ${callPath.joinToString(" → ")}",
          ),
        )
      }
  }

  private fun reportSuspendFunctions(unit: CodeUnit, scope: CallScope) {
    unit.elements
      .filterIsInstance<KtNamedFunction>()
      .filter { it.hasModifier(KtTokens.SUSPEND_KEYWORD) }
      .forEach { function ->
        report(Finding(Entity.from(function.nameIdentifier ?: function), "${scope.description}: `${displayName(unit.key.qualifiedName)}` is a suspend function"))
      }
  }

  companion object {
    private const val ScopesKey: String = "scopes"
  }
}

/** One named scope of [ForbiddenCallInScope]. */
internal data class CallScope(
  val description: String,
  val declarations: List<String>,
  val packages: List<String>,
  val files: List<String>,
  val exceptDeclarations: List<String>,
  val exceptFiles: List<String>,
  val exceptDeclaringFile: Boolean,
  val followCalls: Boolean,
  val forbidden: List<String>,
  val forbiddenWriters: ForbiddenWriters?,
  val forbidSuspendFunctions: Boolean,
) {
  /** [qualifiedName] is a forbidden name, a member of one, or starts with the prefix of an entry ending in `*`. */
  fun forbids(qualifiedName: String): Boolean = forbidden.any { entry ->
    if (entry.endsWith(Wildcard)) qualifiedName.startsWith(entry.dropLast(1)) else qualifiedName.isSameOrMemberOf(entry)
  }

  /** The unit with [qualifiedName] in [packageName] and [fileName] is a declaration of the scope itself. */
  fun contains(qualifiedName: String, packageName: String, fileName: String): Boolean {
    val included: Boolean = declarations.any { qualifiedName.isSameOrMemberOf(it) } ||
      packages.any { packageName.isSameOrMemberOf(it) } ||
      fileName in files
    return included && excludes(qualifiedName, fileName).not()
  }

  /** The unit with [qualifiedName] in [fileName] is removed from the scope, also when a call reaches it. */
  fun excludes(qualifiedName: String, fileName: String): Boolean = fileName in exceptFiles || exceptDeclarations.any { qualifiedName.isSameOrMemberOf(it) }

  companion object {
    private const val Wildcard: String = "*"

    private const val WritersKey: String = "forbiddenWriters"

    fun of(name: String, config: Config): CallScope = CallScope(
      description = config.valueOrDefault("description", name),
      declarations = config.valueOrDefault("declarations", emptyList()),
      packages = config.valueOrDefault("packages", emptyList()),
      files = config.valueOrDefault("files", emptyList()),
      exceptDeclarations = config.valueOrDefault("exceptDeclarations", emptyList()),
      exceptFiles = config.valueOrDefault("exceptFiles", emptyList()),
      exceptDeclaringFile = config.valueOrDefault("exceptDeclaringFile", false),
      followCalls = config.valueOrDefault("followCalls", false),
      forbidden = config.valueOrDefault("forbidden", emptyList()),
      forbiddenWriters = config.takeIf { WritersKey in it.subConfigKeys() }?.let { ForbiddenWriters.of(it.subConfig(WritersKey)) },
      forbidSuspendFunctions = config.valueOrDefault("forbidSuspendFunctions", false),
    )
  }
}

/** The functions of a [CallScope] forbidden because their calls reach one of [calls]. */
internal data class ForbiddenWriters(
  val packages: List<String>,
  val calls: List<String>,
  val except: List<String>,
) {
  /** The function [qualifiedName] in [packageName] becomes forbidden once its calls reach one of [calls]. */
  fun isCandidate(qualifiedName: String, packageName: String): Boolean =
    packages.any { packageName.isSameOrMemberOf(it) } && except.none { qualifiedName.isSameOrMemberOf(it) }

  fun isWriteCall(qualifiedName: String): Boolean = calls.any { qualifiedName.isSameOrMemberOf(it) }

  companion object {
    fun of(config: Config): ForbiddenWriters = ForbiddenWriters(
      packages = config.valueOrDefault("packages", emptyList()),
      calls = config.valueOrDefault("calls", emptyList()),
      except = config.valueOrDefault("except", emptyList()),
    )
  }
}

/** Segment match: `a.b` covers `a.b` and `a.b.C`, never `a.bc`. */
internal fun String.isSameOrMemberOf(prefix: String): Boolean = this == prefix || startsWith("$prefix.")

/** The name a finding or a call path shows: package, `Companion` and `<init>` dropped, `TargetBranch.isProtected`. */
internal fun displayName(qualifiedName: String): String {
  val segments: List<String> = qualifiedName.split('.').filter { it != CompanionName && it != InitName }
  val firstType: Int = segments.indexOfFirst { it.first().isUpperCase() }
  return if (firstType < 0) segments.last() else segments.drop(firstType).joinToString(".")
}
