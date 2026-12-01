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

import org.jetbrains.kotlin.psi.KtAnonymousInitializer
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtCallableReferenceExpression
import org.jetbrains.kotlin.psi.KtCatchClause
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassBody
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtDeclarationWithBody
import org.jetbrains.kotlin.psi.KtDestructuringDeclaration
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtEnumEntry
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtForExpression
import org.jetbrains.kotlin.psi.KtFunctionLiteral
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtNullableType
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtSecondaryConstructor
import org.jetbrains.kotlin.psi.KtSuperExpression
import org.jetbrains.kotlin.psi.KtSuperTypeCallEntry
import org.jetbrains.kotlin.psi.KtSuperTypeList
import org.jetbrains.kotlin.psi.KtThisExpression
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.KtValueArgumentName
import org.jetbrains.kotlin.psi.KtWhenExpression
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType
import org.jetbrains.kotlin.psi.psiUtil.isPrivate
import java.nio.file.Files
import java.nio.file.Path
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.Path
import kotlin.io.path.extension
import kotlin.io.path.fileSize
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.name
import kotlin.io.path.readText

/** The name a companion object without a name of its own carries. */
internal const val CompanionName: String = "Companion"

/** The last segment of the unit that holds the constructors, the initializers and the initialized properties of a class. */
internal const val InitName: String = "<init>"

/** A unit of [CodeUnit.collect], equal for the index copy and the Detekt copy of one file. */
internal data class UnitKey(val path: String, val qualifiedName: String, val ordinal: Int)

/**
 * A function, a top-level property, the accessors, the delegate, the receiver type and, without an initializer, the type
 * of a member property, or the constructors, initializers and initialized properties of a class: the granularity at
 * which [ForbiddenCallInScope] follows calls and checks references.
 */
internal class CodeUnit(
  val key: UnitKey,
  val packageName: String,
  val fileName: String,
  val elements: List<KtElement>,
  val isFunction: Boolean,
  /** A private top-level declaration or a member of one: visible in its own file only. */
  val isFilePrivate: Boolean,
) {
  companion object {
    fun collect(file: KtFile, path: String): List<CodeUnit> {
      val packageName: String = file.packageFqName.asString()
      val ordinals: MutableMap<String, Int> = mutableMapOf()
      val units: MutableList<CodeUnit> = mutableListOf()

      fun add(qualifiedName: String, elements: List<KtElement>, isFunction: Boolean, isFilePrivate: Boolean) {
        val ordinal: Int = ordinals.getOrDefault(qualifiedName, 0)
        ordinals[qualifiedName] = ordinal + 1
        units.add(CodeUnit(UnitKey(path, qualifiedName, ordinal), packageName, file.name, elements, isFunction, isFilePrivate))
      }

      fun visit(declarations: List<KtDeclaration>, owner: String, topLevel: Boolean, ownerIsFilePrivate: Boolean) {
        declarations.forEach { declaration ->
          val isFilePrivate: Boolean = ownerIsFilePrivate || topLevel && declaration.isPrivate()
          when (declaration) {
            is KtNamedFunction -> declaration.name?.let { add(owner.child(it), listOf(declaration), isFunction = true, isFilePrivate) }
            is KtProperty -> declaration.name?.let { name ->
              val elements: List<KtElement> =
                if (topLevel) {
                  listOf(declaration)
                } else {
                  val type: KtTypeReference? = declaration.typeReference.takeIf { declaration.initializer == null }
                  listOfNotNull(type, declaration.receiverTypeReference, declaration.delegateExpression, declaration.getter, declaration.setter)
                }
              if (elements.isNotEmpty()) add(owner.child(name), elements, isFunction = false, isFilePrivate)
            }
            is KtClassOrObject -> {
              val className: String = classNameOf(declaration) ?: return@forEach
              val qualifiedName: String = owner.child(className)
              val members: List<KtDeclaration> = declaration.declarations
              val initElements: List<KtElement> =
                listOfNotNull(declaration.primaryConstructor, declaration.getSuperTypeList(), (declaration as? KtEnumEntry)?.initializerList) +
                members.filterIsInstance<KtProperty>().filter { it.initializer != null }.flatMap { listOfNotNull(it.typeReference, it.initializer) } +
                members.filter { it is KtAnonymousInitializer || it is KtSecondaryConstructor }
              add("$qualifiedName.$InitName", initElements, isFunction = false, isFilePrivate)
              visit(declaration.declarations, qualifiedName, topLevel = false, isFilePrivate)
            }
          }
        }
      }

      visit(file.declarations, packageName, topLevel = true, ownerIsFilePrivate = false)
      return units
    }
  }
}

/** The units of one scope and, for each, the chain of units through which the scope reaches it. */
internal class ScopeReach(private val predecessorByKey: Map<UnitKey, UnitKey?>) {
  /** The display names from a scope declaration to [key], `null` when the scope does not reach it. */
  fun callPathTo(key: UnitKey): List<String>? {
    if (key !in predecessorByKey) return null
    val path: MutableList<String> = mutableListOf()
    var current: UnitKey? = key
    while (current != null) {
      path.add(displayName(current.qualifiedName))
      current = predecessorByKey[current]
    }
    return path.reversed()
  }
}

/**
 * Every declaration of the Kotlin files below one source root, parsed from disk once per Detekt run.
 * Detekt hands a rule one file at a time; the index is what lets a rule follow a call into another file.
 */
internal class SourceRootIndex private constructor(files: List<KtFile>, private val pathByFile: IdentityHashMap<KtFile, String>) {

  private val units: List<CodeUnit> = files.flatMap { CodeUnit.collect(it, pathOf(it)) }

  private val unitsByName: Map<String, List<CodeUnit>> = units.groupBy { it.key.qualifiedName }

  private val classes: Map<String, KtClassOrObject> = files
    .flatMap { it.collectDescendantsOfType<KtClassOrObject>() }
    .mapNotNull { declaration -> qualifiedNameOf(declaration)?.let { it to declaration } }
    .toMap()

  private val properties: Map<String, KtDeclaration> = buildMap {
    files.forEach { file ->
      file.declarations.filterIsInstance<KtProperty>().forEach { property -> property.name?.let { put(file.packageFqName.asString().child(it), property) } }
    }
    classes.forEach { (qualifiedName, declaration) ->
      declaration.declarations.filterIsInstance<KtProperty>().forEach { property -> property.name?.let { put("$qualifiedName.$it", property) } }
      declaration.primaryConstructorParameters.filter { it.hasValOrVar() }.forEach { parameter -> parameter.name?.let { put("$qualifiedName.$it", parameter) } }
    }
  }

  private val supertypesByName: ConcurrentHashMap<String, List<String>> = ConcurrentHashMap()

  /** The classes whose supertypes the current thread resolves right now; a class among them has none yet. */
  private val supertypesInProgress: ThreadLocal<MutableSet<String>> = ThreadLocal.withInitial { mutableSetOf() }

  /** The direct subtypes of each class, by fully qualified name. */
  private val subtypesByName: Map<String, List<String>> by lazy {
    classes.keys.flatMap { qualifiedName -> supertypesOf(qualifiedName).map { supertype -> supertype to qualifiedName } }.groupBy({ it.first }, { it.second })
  }

  private val calleesByKey: ConcurrentHashMap<UnitKey, List<CodeUnit>> = ConcurrentHashMap()

  /** The simple names of every function and property, constructor and local class properties included; local variables stay out. */
  private val simpleNames: Set<String> = (unitsByName.keys + properties.keys).map { it.substringAfterLast('.') }.toSet() +
    files.flatMap { file ->
      file.collectDescendantsOfType<KtNamedFunction>().mapNotNull { it.name } +
        file.collectDescendantsOfType<KtProperty>().filter { it.parent is KtClassBody }.mapNotNull { it.name }
    }

  private val reaches: ConcurrentHashMap<CallScope, ScopeReach> = ConcurrentHashMap()

  private val writers: ConcurrentHashMap<ForbiddenWriters, Map<String, String>> = ConcurrentHashMap()

  fun pathOf(file: KtFile): String = pathByFile[file] ?: normalizedPath(Path(file.virtualFilePath))

  fun classNamed(qualifiedName: String): KtClassOrObject? = classes[qualifiedName]

  fun functionsNamed(qualifiedName: String): List<KtNamedFunction> =
    unitsByName[qualifiedName].orEmpty().filter { it.isFunction }.flatMap { it.elements }.filterIsInstance<KtNamedFunction>()

  fun propertyNamed(qualifiedName: String): KtDeclaration? = properties[qualifiedName]

  /** The direct supertypes of the class [qualifiedName], resolved once; empty for a class outside this index. */
  fun supertypesOf(qualifiedName: String): List<String> {
    supertypesByName[qualifiedName]?.let { return it }
    val declaration: KtClassOrObject = classes[qualifiedName] ?: return emptyList()
    val inProgress: MutableSet<String> = supertypesInProgress.get()
    if (inProgress.add(qualifiedName).not()) return emptyList()
    try {
      val supertypes: List<String> = NameResolver(this).supertypesOf(declaration)
      return supertypesByName.putIfAbsent(qualifiedName, supertypes) ?: supertypes
    } finally {
      inProgress.remove(qualifiedName)
    }
  }

  /** A top-level function or property [qualifiedName] of this index declares a receiver type. */
  fun isExtension(qualifiedName: String): Boolean =
    functionsNamed(qualifiedName).any { it.receiverTypeReference != null } || (propertyNamed(qualifiedName) as? KtProperty)?.receiverTypeReference != null

  fun declaresSimpleName(name: String): Boolean = name in simpleNames

  fun contains(qualifiedName: String): Boolean = qualifiedName in classes || qualifiedName in unitsByName || qualifiedName in properties

  /** The paths of the files that declare [qualifiedName] or a member of it. */
  fun declaringPathsOf(qualifiedName: String): Set<String> =
    units.filter { it.key.qualifiedName.isSameOrMemberOf(qualifiedName) }.map { it.key.path }.toSet()

  fun reachOf(scope: CallScope): ScopeReach = reaches.computeIfAbsent(scope) { computeReach(it) }

  fun isForbidden(scope: CallScope, qualifiedName: String): Boolean = scope.forbids(qualifiedName) || writeCallOf(scope, qualifiedName) != null

  /** The first write call that the function [qualifiedName] reaches, if it is a writer of [CallScope.forbiddenWriters]. */
  fun writeCallOf(scope: CallScope, qualifiedName: String): String? {
    val forbiddenWriters: ForbiddenWriters = scope.forbiddenWriters ?: return null
    return writers.computeIfAbsent(forbiddenWriters) { computeWriters(it) }[qualifiedName]
  }

  private fun computeWriters(forbiddenWriters: ForbiddenWriters): Map<String, String> {
    val resolver = NameResolver(this)
    val writeCallByKey: MutableMap<UnitKey, String?> = mutableMapOf()
    fun writeCallIn(unit: CodeUnit): String? {
      if (unit.key in writeCallByKey) return writeCallByKey[unit.key]
      val writeCall: String? = unit.elements
        .flatMap { it.collectDescendantsOfType<KtNameReferenceExpression>() }
        .firstNotNullOfOrNull { reference -> resolver.candidatesOf(reference).firstOrNull { forbiddenWriters.isWriteCall(it) } }
      writeCallByKey[unit.key] = writeCall
      return writeCall
    }

    val result: MutableMap<String, String> = mutableMapOf()
    units.filter { it.isFunction && forbiddenWriters.isCandidate(it.key.qualifiedName, it.packageName) }.forEach { root ->
      if (root.key.qualifiedName in result) return@forEach
      val visited: MutableSet<UnitKey> = mutableSetOf(root.key)
      val queue: ArrayDeque<CodeUnit> = ArrayDeque(listOf(root))
      while (queue.isNotEmpty()) {
        val unit: CodeUnit = queue.removeFirst()
        val writeCall: String? = writeCallIn(unit)
        if (writeCall != null) {
          result[root.key.qualifiedName] = writeCall
          return@forEach
        }
        calleesOf(unit).filter { visited.add(it.key) }.forEach { queue.add(it) }
      }
    }
    return result
  }

  private fun computeReach(scope: CallScope): ScopeReach {
    val predecessorByKey: MutableMap<UnitKey, UnitKey?> = LinkedHashMap()
    val queue: ArrayDeque<CodeUnit> = ArrayDeque()
    units.filter { scope.contains(it.key.qualifiedName, it.packageName, it.fileName) }.forEach { root ->
      predecessorByKey[root.key] = null
      queue.add(root)
    }
    if (scope.followCalls.not()) return ScopeReach(predecessorByKey)

    while (queue.isNotEmpty()) {
      val caller: CodeUnit = queue.removeFirst()
      calleesOf(caller)
        .filter { it.key !in predecessorByKey && isForbidden(scope, it.key.qualifiedName).not() && scope.excludes(it.key.qualifiedName, it.fileName).not() }
        .forEach { callee ->
          predecessorByKey[callee.key] = caller.key
          queue.add(callee)
        }
    }
    return ScopeReach(predecessorByKey)
  }

  /**
   * The units a call or a property read in [caller] reaches: each overload and override of a function, the init unit of a
   * constructed class, the unit of a property. They depend on the caller alone, so every scope shares them.
   */
  private fun calleesOf(caller: CodeUnit): List<CodeUnit> {
    calleesByKey[caller.key]?.let { return it }
    val resolver = NameResolver(this)
    val (calls: List<KtNameReferenceExpression>, reads: List<KtNameReferenceExpression>) = caller.elements
      .flatMap { it.collectDescendantsOfType<KtNameReferenceExpression>() }
      .partition { NameResolver.isCallLike(it) || NameResolver.isSuperConstructorCall(it) }
    val calledNames: List<String> = calls.flatMap { resolver.candidatesOf(it) }
    val readProperties: List<CodeUnit> = reads.flatMap { resolver.candidatesOf(it) }.flatMap { name -> unitsByName[name].orEmpty().filter { it.isFunction.not() } }
    val delegatedSupertypes: List<String> = caller.elements
      .flatMap { it.collectDescendantsOfType<KtSecondaryConstructor>() }
      .filter { it.getDelegationCallOrNull()?.isCallToThis == false }
      .mapNotNull { constructor -> constructor.getStrictParentOfType<KtClassOrObject>()?.let { qualifiedNameOf(it) } }
      .flatMap { supertypesOf(it) }
    val callees: List<CodeUnit> = calledNames.flatMap { qualifiedName ->
      val member: String = qualifiedName.substringAfterLast('.')
      val overrides: List<String> = subtypesOf(qualifiedName.substringBeforeLast('.', "")).map { "$it.$member" }
      (listOf(qualifiedName) + overrides).flatMap { function -> unitsByName[function].orEmpty().filter { it.isFunction } }
    } + (calledNames + delegatedSupertypes).flatMap { unitsByName["$it.$InitName"].orEmpty() } + readProperties
    val visibleCallees: List<CodeUnit> = callees.filter { it.isFilePrivate.not() || it.key.path == caller.key.path }
    return calleesByKey.putIfAbsent(caller.key, visibleCallees) ?: visibleCallees
  }

  private fun subtypesOf(qualifiedName: String, visited: MutableSet<String> = mutableSetOf()): List<String> =
    subtypesByName[qualifiedName].orEmpty().filter { visited.add(it) }.flatMap { listOf(it) + subtypesOf(it, visited) }

  companion object {
    private val cache: MutableMap<Path, CachedIndex> = mutableMapOf()

    /** The index of the source root of [file], from the cache while no file below the root changed. */
    fun of(file: KtFile): SourceRootIndex {
      val root: Path = sourceRootOf(file) ?: return SourceRootIndex(listOf(file), IdentityHashMap())
      synchronized(cache) {
        val fingerprint: List<FileFingerprint> = fingerprintOf(root)
        val cached: CachedIndex? = cache[root]
        if (cached != null && cached.fingerprint == fingerprint && cached.project === file.project) return cached.index

        val factory = KtPsiFactory(file.project, markGenerated = false)
        val pathByFile: IdentityHashMap<KtFile, String> = IdentityHashMap()
        val files: List<KtFile> = fingerprint.map { entry ->
          factory.createFile(Path(entry.path).name, Path(entry.path).readText().replace("\r\n", "\n")).also { pathByFile[it] = entry.path }
        }
        return SourceRootIndex(files, pathByFile).also { cache[root] = CachedIndex(fingerprint, file.project, it) }
      }
    }

    /** The directory the package path of [file] starts in; `null` for a file outside such a directory or without a package. */
    private fun sourceRootOf(file: KtFile): Path? {
      val packageSegments: List<String> = file.packageFqName.pathSegments().map { it.asString() }
      if (packageSegments.isEmpty()) return null
      val directory: Path = requireNotNull(Path(file.virtualFilePath).toAbsolutePath().normalize().parent) { "${file.virtualFilePath} has no directory" }
      if (directory.nameCount < packageSegments.size) return null
      val tail: List<String> = (directory.nameCount - packageSegments.size until directory.nameCount).map { directory.getName(it).toString() }
      if (tail != packageSegments) return null
      return generateSequence(directory) { it.parent }.drop(packageSegments.size).first()
    }

    private fun fingerprintOf(root: Path): List<FileFingerprint> = Files.walk(root).use { paths ->
      paths.filter { it.extension == "kt" && Files.isRegularFile(it) }
        .map { FileFingerprint(normalizedPath(it), it.fileSize(), it.getLastModifiedTime().toMillis()) }
        .toList()
        .sortedBy { it.path }
    }

    private fun normalizedPath(path: Path): String = path.toAbsolutePath().normalize().toString()
  }

  private data class FileFingerprint(val path: String, val size: Long, val lastModifiedMillis: Long)

  private class CachedIndex(val fingerprint: List<FileFingerprint>, val project: Any, val index: SourceRootIndex)
}

/**
 * Resolves a name in a Kotlin file to the fully qualified names it may stand for, from the syntax tree and
 * a [SourceRootIndex]. A member the index finds resolves to exactly one name; any other name to every name
 * the imports, the package and the Kotlin default imports allow.
 */
internal class NameResolver(private val index: SourceRootIndex) {

  private val importsByFile: IdentityHashMap<KtFile, FileImports> = IdentityHashMap()

  /** The fully qualified names [reference] may stand for; empty for a local variable or a parameter. */
  fun candidatesOf(reference: KtNameReferenceExpression): List<String> = candidatesOf(reference, depth = 0)

  private fun candidatesOf(reference: KtNameReferenceExpression, depth: Int): List<String> {
    if (depth > MaxDepth) return emptyList()
    val name: String = reference.getReferencedName()
    val parent = reference.parent
    if (parent is KtValueArgumentName) return emptyList()

    if (parent is KtUserType && parent.referenceExpression == reference) {
      val qualifier: KtUserType = parent.qualifier ?: return typeCandidates(name, reference, depth)
      val qualifierReference: KtNameReferenceExpression = qualifier.referenceExpression as? KtNameReferenceExpression ?: return emptyList()
      val packageQualified: List<String> = listOf("${qualifier.text}.$name").filter { PackageName.matches(qualifier.text) }
      return packageQualified + candidatesOf(qualifierReference, depth + 1).map { "$it.$name" }
    }

    val callLike: Boolean = isCallLike(reference)
    val receiver: KtExpression? = receiverOf(reference)
    if (receiver is KtSuperExpression) superMemberOf(receiver, name, callLike, depth)?.let { return listOf(it) }
    if (receiver != null) {
      val receiverType: ResolvedType? = typeOf(receiver, depth + 1)
      if (receiverType != null) memberOf(receiverType, name, callLike, mutableSetOf(), depth + 1)?.let { return listOf(it) }
      if (isLocal(name, reference)) return emptyList()
      val externalMember: List<String> = receiverType?.takeIf { index.classNamed(it.qualifiedName) == null }?.let { type ->
        listOf("${type.qualifiedName}.$name") + if (type.isStatic) listOf("${type.qualifiedName}.$CompanionName.$name") else emptyList()
      }.orEmpty()
      val chainedMember: List<String> = if (receiverType == null) externalMemberChainOf(receiver, name, depth) else emptyList()
      val packageQualified: List<String> = listOf("${receiver.text}.$name").filter { receiverType == null && PackageName.matches(receiver.text) }
      return externalMember + chainedMember + packageQualified + topLevelCandidates(name, reference, callLike, hasReceiver = true)
    }

    if (isLocal(name, reference)) return emptyList()
    enclosingMemberOf(name, reference, callLike, depth)?.let { return listOf(it) }
    return topLevelCandidates(name, reference, callLike, hasReceiver = false)
  }

  /**
   * `Client.labels.create` for `client.labels.create(…)`: the type of `labels`, a member of a class outside the index, is unknown,
   * so [name] counts as a member of the member itself.
   */
  private fun externalMemberChainOf(receiver: KtExpression, name: String, depth: Int): List<String> {
    val receiverName: KtNameReferenceExpression = lastNameOf(receiver) ?: return emptyList()
    return candidatesOf(receiverName, depth + 1).filter { isMemberOfExternalClass(it) }.map { "$it.$name" }
  }

  private fun isMemberOfExternalClass(qualifiedName: String): Boolean {
    val owner: String = qualifiedName.substringBeforeLast('.', "")
    return owner.isNotEmpty() && isExternalClass(owner)
  }

  /** [qualifiedName] ends in a capitalized name that the index does not declare: a class outside the source root. */
  private fun isExternalClass(qualifiedName: String): Boolean =
    index.contains(qualifiedName).not() && qualifiedName.substringAfterLast('.').first().isUpperCase()

  /** The member [name] that `super.name` or `super<Base>.name` calls: the first supertype of the enclosing class that has it. */
  private fun superMemberOf(receiver: KtSuperExpression, name: String, callLike: Boolean, depth: Int): String? {
    val supertypes: List<String> = receiver.superTypeQualifier?.let { qualifier -> listOfNotNull(resolveType(qualifier, depth + 1)?.qualifiedName) }
      ?: receiver.getStrictParentOfType<KtClassOrObject>()?.let { qualifiedNameOf(it) }?.let { index.supertypesOf(it) }.orEmpty()
    return supertypes.firstNotNullOfOrNull { memberOf(ResolvedType(it, isStatic = false), name, callLike, mutableSetOf(), depth + 1) }
  }

  private fun typeCandidates(name: String, at: KtElement, depth: Int): List<String> {
    enclosingMemberOf(name, at, callLike = false, depth)?.takeIf { index.classNamed(it) != null }?.let { return listOf(it) }
    return topLevelCandidates(name, at, callLike = false, hasReceiver = false)
  }

  /**
   * The top-level names [name] may stand for. With [hasReceiver], a declaration of the index counts only as an
   * extension: `f.format(at)` never calls a top-level `format` without a receiver.
   */
  private fun topLevelCandidates(name: String, at: KtElement, callLike: Boolean, hasReceiver: Boolean): List<String> {
    fun applies(qualifiedName: String): Boolean = hasReceiver.not() || index.contains(qualifiedName).not() || index.isExtension(qualifiedName)

    val imports: FileImports = importsOf(at.containingKtFile)
    imports.explicit[name]?.filter { applies(it) }?.takeIf { it.isNotEmpty() }?.let { return it }
    val packageName: String = at.containingKtFile.packageFqName.asString()
    val inIndex: String? = (listOf(packageName.child(name)) + imports.starPackages.map { "$it.$name" }).firstOrNull { index.contains(it) && applies(it) }
    if (inIndex != null) return listOf(inIndex)

    val upperCase: Boolean = name.first().isUpperCase()
    return buildList {
      add(packageName.child(name))
      imports.starPackages.forEach { add("$it.$name") }
      if ((callLike || upperCase) && index.declaresSimpleName(name).not()) DefaultImports.forEach { add("$it.$name") }
    }.filter { applies(it) }
  }

  /**
   * A member of a class around [at], of its companion or its supertypes, or a member of the receiver of an extension function
   * around [at]; the companion of an extension receiver is no implicit receiver.
   */
  private fun enclosingMemberOf(name: String, at: KtElement, callLike: Boolean, depth: Int): String? {
    var element: KtElement? = at
    while (element != null) {
      val enclosing: ResolvedType? = when (element) {
        is KtClassOrObject -> qualifiedNameOf(element)?.takeIf { element.getSuperTypeList()?.textRange?.contains(at.textRange) != true }
          ?.let { ResolvedType(it, isStatic = false) }
        is KtNamedFunction -> element.receiverTypeReference?.takeIf { it.textRange.contains(at.textRange).not() }?.let { resolveType(it, depth + 1) }
        else -> null
      }
      if (enclosing != null) {
        memberOf(enclosing, name, callLike, mutableSetOf(), depth + 1)?.let { return it }
        if (element is KtClassOrObject) memberOf(enclosing.copy(isStatic = true), name, callLike, mutableSetOf(), depth + 1)?.let { return it }
      }
      element = element.parent as? KtElement
    }
    return null
  }

  /** The member [name] of [type]: a function, a property or a nested class; for a static receiver also of its companion. */
  private fun memberOf(type: ResolvedType, name: String, callLike: Boolean, visited: MutableSet<String>, depth: Int): String? {
    if (depth > MaxDepth) return null
    if (visited.add(type.qualifiedName).not()) return null
    val qualifiedName = "${type.qualifiedName}.$name"
    val declared: Boolean = index.propertyNamed(qualifiedName) != null || callLike && index.functionsNamed(qualifiedName).isNotEmpty()
    if (declared) return qualifiedName
    val declaration: KtClassOrObject = index.classNamed(type.qualifiedName) ?: return null
    if (declaration is KtEnumEntry) return memberOf(ResolvedType(type.qualifiedName.substringBeforeLast('.'), isStatic = false), name, callLike, visited, depth + 1)

    if (type.isStatic) {
      if (index.classNamed(qualifiedName) != null) return qualifiedName
      if (declaration !is KtObjectDeclaration) {
        val companion: String? = declaration.companionObjects.firstOrNull()?.let { "${type.qualifiedName}.${classNameOf(it)}" }
        companion?.let { memberOf(ResolvedType(it, isStatic = false), name, callLike, visited, depth + 1) }?.let { return it }
        return index.supertypesOf(type.qualifiedName)
          .filter { (index.classNamed(it) as? KtClass)?.isInterface() != true }
          .firstNotNullOfOrNull { memberOf(ResolvedType(it, isStatic = true), name, callLike, visited, depth + 1) }
      }
    }

    return index.supertypesOf(type.qualifiedName).firstNotNullOfOrNull { memberOf(ResolvedType(it, isStatic = false), name, callLike, visited, depth + 1) }
  }

  /** The declared or initialized type of [expression], when the syntax tree names it. */
  private fun typeOf(expression: KtExpression, depth: Int): ResolvedType? {
    if (depth > MaxDepth) return null
    return when (expression) {
      is KtParenthesizedExpression -> expression.expression?.let { typeOf(it, depth + 1) }
      is KtThisExpression -> thisTypeOf(expression, depth)
      else -> lastNameOf(expression)?.let { typeOfReference(it, asCall = isCallLike(it), depth) }
    }
  }

  private fun typeOfReference(reference: KtNameReferenceExpression, asCall: Boolean, depth: Int): ResolvedType? {
    if (asCall.not() && receiverOf(reference) == null) {
      localDeclarationOf(reference.getReferencedName(), reference)?.let { return typeOfDeclaration(it, depth + 1) }
    }
    return candidatesOf(reference, depth + 1).firstNotNullOfOrNull { qualifiedName ->
      when {
        index.classNamed(qualifiedName) != null -> ResolvedType(qualifiedName, isStatic = asCall.not())
        isExternalClass(qualifiedName) -> ResolvedType(qualifiedName, isStatic = asCall.not())
        asCall -> index.functionsNamed(qualifiedName).firstOrNull()?.let { returnTypeOf(it, depth + 1) }
        else -> index.propertyNamed(qualifiedName)?.let { typeOfDeclaration(it, depth + 1) }
      }
    }
  }

  private fun thisTypeOf(expression: KtThisExpression, depth: Int): ResolvedType? {
    var element: KtElement? = expression
    while (element != null) {
      when (element) {
        is KtNamedFunction -> element.receiverTypeReference?.let { return resolveType(it, depth + 1) }
        is KtClassOrObject -> return qualifiedNameOf(element)?.let { ResolvedType(it, isStatic = false) }
      }
      element = element.parent as? KtElement
    }
    return null
  }

  private fun returnTypeOf(function: KtNamedFunction, depth: Int): ResolvedType? {
    function.typeReference?.let { return resolveType(it, depth) }
    if (function.hasBlockBody()) return null
    return function.bodyExpression?.let { typeOf(it, depth + 1) }
  }

  private fun typeOfDeclaration(declaration: KtDeclaration, depth: Int): ResolvedType? {
    if (depth > MaxDepth) return null
    return when (declaration) {
      is KtProperty -> declaration.typeReference?.let { resolveType(it, depth) } ?: declaration.initializer?.let { typeOf(it, depth + 1) }
      is KtParameter -> declaration.typeReference?.let { resolveType(it, depth) }
      else -> null
    }
  }

  /** The supertypes [declaration] lists, by the names [resolveType] gives them; the enum class for an enum entry. */
  fun supertypesOf(declaration: KtClassOrObject): List<String> {
    if (declaration is KtEnumEntry) return listOfNotNull(declaration.getStrictParentOfType<KtClassOrObject>()?.let { qualifiedNameOf(it) })
    return declaration.superTypeListEntries.mapNotNull { entry -> entry.typeReference?.let { resolveType(it, depth = 0)?.qualifiedName } }
  }

  /** The class [typeReference] names: the one the index holds, else the first name the imports and the package allow. */
  private fun resolveType(typeReference: KtTypeReference, depth: Int): ResolvedType? {
    if (depth > MaxDepth) return null
    var typeElement = typeReference.typeElement
    while (typeElement is KtNullableType) typeElement = typeElement.innerType
    val reference: KtNameReferenceExpression = (typeElement as? KtUserType)?.referenceExpression as? KtNameReferenceExpression ?: return null
    val candidates: List<String> = candidatesOf(reference, depth + 1)
    return (candidates.firstOrNull { index.classNamed(it) != null } ?: candidates.firstOrNull())?.let { ResolvedType(it, isStatic = false) }
  }

  private fun isLocal(name: String, at: KtElement): Boolean = localDeclarationOf(name, at) != null || isImplicitIt(name, at)

  private fun isImplicitIt(name: String, at: KtElement): Boolean =
    name == ImplicitParameter && at.getStrictParentOfType<KtFunctionLiteral>()?.valueParameters?.isEmpty() == true

  /**
   * The parameter, local variable, local function or member of an anonymous object [name] declares between [at] and the
   * enclosing named class or file; a local function sees itself.
   */
  private fun localDeclarationOf(name: String, at: KtElement): KtDeclaration? {
    var child: KtElement = at
    var element: KtElement? = at.parent as? KtElement
    while (element != null && element !is KtFile && (element !is KtClassOrObject || qualifiedNameOf(element) == null)) {
      val found: KtDeclaration? = when (element) {
        is KtClassOrObject -> element.declarations.firstOrNull { (it is KtNamedFunction || it is KtProperty) && it.name == name }
        is KtNamedFunction -> element.takeIf { it.isLocal && it.name == name } ?: parameterOf(element, name)
        is KtDeclarationWithBody -> parameterOf(element, name)
        is KtForExpression -> element.loopParameter?.takeIf { it.name == name }
          ?: element.destructuringDeclaration?.entries?.firstOrNull { it.name == name }
        is KtCatchClause -> element.catchParameter?.takeIf { it.name == name }
        is KtWhenExpression -> element.subjectVariable?.takeIf { it.name == name }
        is KtProperty -> if (child == element.initializer || child == element.delegate) primaryConstructorParameterOf(element, name) else null
        is KtAnonymousInitializer -> primaryConstructorParameterOf(element, name)
        is KtSuperTypeList -> (element.parent as? KtClassOrObject)?.primaryConstructorParameters?.firstOrNull { it.name == name }
        is KtBlockExpression -> element.statements.takeWhile { it != child }.firstNotNullOfOrNull { statement ->
          when (statement) {
            is KtProperty -> statement.takeIf { it.name == name }
            is KtNamedFunction -> statement.takeIf { it.name == name }
            is KtDestructuringDeclaration -> statement.entries.firstOrNull { it.name == name }
            else -> null
          }
        }
        else -> null
      }
      if (found != null) return found
      child = element
      element = element.parent as? KtElement
    }
    return null
  }

  /** The parameter [name] of [function], a destructured lambda parameter included. */
  private fun parameterOf(function: KtDeclarationWithBody, name: String): KtDeclaration? = function.valueParameters.firstNotNullOfOrNull { parameter ->
    parameter.takeIf { it.name == name } ?: parameter.destructuringDeclaration?.entries?.firstOrNull { it.name == name }
  }

  /** The primary-constructor parameter [name] of the class whose body holds [member]. */
  private fun primaryConstructorParameterOf(member: KtDeclaration, name: String): KtParameter? =
    ((member.parent as? KtClassBody)?.parent as? KtClassOrObject)?.primaryConstructorParameters?.firstOrNull { it.name == name }

  private fun importsOf(file: KtFile): FileImports = importsByFile.getOrPut(file) {
    val directives: List<KtImportDirective> = file.importDirectives
    FileImports(
      explicit = directives.filter { it.isAllUnder.not() }.mapNotNull { directive ->
        val importedName: String = directive.importedFqName?.asString() ?: return@mapNotNull null
        (directive.aliasName ?: importedName.substringAfterLast('.')) to importedName
      }.groupBy({ it.first }, { it.second }),
      starPackages = directives.filter { it.isAllUnder }.mapNotNull { it.importedFqName?.asString() },
    )
  }

  /** [explicit] maps a name to every import of it: two packages may each contribute an overload. */
  private class FileImports(val explicit: Map<String, List<String>>, val starPackages: List<String>)

  /** A class, of the index or outside it; [isStatic] when the expression names the class itself rather than an instance of it. */
  private data class ResolvedType(val qualifiedName: String, val isStatic: Boolean)

  companion object {
    private const val MaxDepth: Int = 12
    private const val ImplicitParameter: String = "it"
    private val PackageName: Regex = Regex("""[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*""")

    /** The packages every Kotlin/JVM file imports without an import directive. */
    private val DefaultImports: List<String> = listOf(
      "kotlin",
      "kotlin.annotation",
      "kotlin.collections",
      "kotlin.comparisons",
      "kotlin.io",
      "kotlin.ranges",
      "kotlin.sequences",
      "kotlin.text",
      "kotlin.jvm",
      "java.lang",
    )

    /** The name is the callee of a call or the name of a callable reference. */
    fun isCallLike(reference: KtNameReferenceExpression): Boolean {
      val parent = reference.parent
      return parent is KtCallExpression && parent.calleeExpression == reference ||
        parent is KtCallableReferenceExpression && parent.callableReference == reference
    }

    /** The name is the class of a super-constructor call in a supertype list: `Base` in `class Sub : Base()`. */
    fun isSuperConstructorCall(reference: KtNameReferenceExpression): Boolean =
      reference.getStrictParentOfType<KtSuperTypeCallEntry>()?.calleeExpression?.constructorReferenceExpression == reference

    /** The receiver of the call or the member access [reference] names, `null` for an unqualified name. */
    private fun receiverOf(reference: KtNameReferenceExpression): KtExpression? {
      val parent = reference.parent
      return when {
        parent is KtQualifiedExpression && parent.selectorExpression == reference -> parent.receiverExpression
        parent is KtCallExpression && parent.calleeExpression == reference ->
          (parent.parent as? KtQualifiedExpression)?.takeIf { it.selectorExpression == parent }?.receiverExpression
        parent is KtCallableReferenceExpression && parent.callableReference == reference -> parent.receiverExpression
        else -> null
      }
    }

    /** The name on which the receiver of [reference] ends: `JobClassification` for `JobClassification.classify(…)`. */
    fun qualifierReferenceOf(reference: KtNameReferenceExpression): KtNameReferenceExpression? {
      val parent = reference.parent
      if (parent is KtUserType && parent.referenceExpression == reference) return parent.qualifier?.referenceExpression as? KtNameReferenceExpression
      return receiverOf(reference)?.let { lastNameOf(it) }
    }

    /** The name [expression] ends on: the name itself, the callee of a call, or the selector of a qualified expression. */
    private fun lastNameOf(expression: KtExpression): KtNameReferenceExpression? = when (expression) {
      is KtNameReferenceExpression -> expression
      is KtCallExpression -> expression.calleeExpression as? KtNameReferenceExpression
      is KtQualifiedExpression -> expression.selectorExpression?.let { lastNameOf(it) }
      else -> null
    }
  }
}

/** The fully qualified name of a class, object or companion outside a function; `null` for a local or anonymous one. */
internal fun qualifiedNameOf(declaration: KtClassOrObject): String? {
  if (declaration.isLocal) return null
  val names: MutableList<String> = mutableListOf()
  var current: KtClassOrObject? = declaration
  while (current != null) {
    names.add(classNameOf(current) ?: return null)
    current = current.getStrictParentOfType<KtClassOrObject>()
  }
  return declaration.containingKtFile.packageFqName.asString().child(names.reversed().joinToString("."))
}

/** The name of a class or object; `Companion` for a companion object without a name of its own. */
internal fun classNameOf(declaration: KtClassOrObject): String? =
  declaration.name ?: CompanionName.takeIf { declaration is KtObjectDeclaration && declaration.isCompanion() }

/** `name` in the root package, `owner.name` elsewhere. */
private fun String.child(name: String): String = if (isEmpty()) name else "$this.$name"
