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
import dev.detekt.api.RequiresAnalysisApi
import dev.detekt.api.Rule
import dev.detekt.api.valueOrDefault
import org.jetbrains.kotlin.analysis.api.expressions.returnType
import org.jetbrains.kotlin.analysis.api.session.analyze
import org.jetbrains.kotlin.analysis.api.types.KaClassType
import org.jetbrains.kotlin.analysis.api.types.KaType
import org.jetbrains.kotlin.analysis.api.types.allSupertypes
import org.jetbrains.kotlin.psi.KtCallableDeclaration
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty

/**
 * A configured class or object holds no mutable state of its own: no `var` property and no `val` of a mutable collection, an atomic
 * reference or another mutable container, in its body, its primary constructor, its nested objects or, for a top-level class, its file.
 * Which classes, and which of their properties are permitted caches, is configured per project; without `classes` the rule reports nothing.
 * A property is named after its owner: the class, the nested object (`com.example.Run.Companion.started`) or, in the file, the package
 * (`com.example.lastRun`).
 *
 * ```yaml
 * neckar-rules:
 *   ClassHoldsNoMutableState:
 *     active: true
 *     classes: ["com.example.Run"]
 *     allowedProperties: ["com.example.Run.mergedCache"]
 * ```
 *
 * A `var` is decided from the syntax tree, a `val` of a mutable type from its resolved type. State behind a `val` of an own
 * class stays out of reach; the class of such a `val` is listed in `classes` itself where it must hold none.
 */
class ClassHoldsNoMutableState(config: Config) : Rule(
  config,
  description = "A configured class holds no mutable state outside its permitted caches.",
), RequiresAnalysisApi {

  private val classes: Set<String> = config.valueOrDefault("classes", emptyList<String>()).toSet()
  private val allowedProperties: Set<String> = config.valueOrDefault("allowedProperties", emptyList<String>()).toSet()

  override fun visitClassOrObject(classOrObject: KtClassOrObject) {
    super.visitClassOrObject(classOrObject)
    val className: String = classOrObject.fqName?.asString() ?: return
    if (className !in classes) return

    classOrObject.primaryConstructorParameters.filter { it.hasValOrVar() }.forEach { reportIfMutable(className, it) }
    reportMutableProperties(classOrObject)
  }

  /** The properties of the file of a configured top-level class, named after its package. */
  override fun visitKtFile(file: KtFile) {
    super.visitKtFile(file)
    val holdsConfiguredClass: Boolean = file.declarations.filterIsInstance<KtClassOrObject>().any { it.fqName?.asString() in classes }
    if (holdsConfiguredClass.not()) return
    file.declarations.filterIsInstance<KtProperty>().forEach { reportIfMutable(file.packageFqName.asString(), it) }
  }

  /** Reports the properties of [classOrObject] and of every object nested in it, each named after its own owner; a configured nested object reports itself. */
  private fun reportMutableProperties(classOrObject: KtClassOrObject) {
    val owner: String = classOrObject.fqName?.asString() ?: return
    classOrObject.declarations.filterIsInstance<KtProperty>().forEach { reportIfMutable(owner, it) }
    classOrObject.declarations.filterIsInstance<KtObjectDeclaration>()
      .filter { it.fqName?.asString() !in classes }
      .forEach { reportMutableProperties(it) }
  }

  private fun reportIfMutable(owner: String, property: KtCallableDeclaration) {
    val name = "$owner.${property.name}"
    if (name in allowedProperties) return
    val kind: String = mutableKindOf(property) ?: return
    report(
      Finding(
        Entity.from(property.nameIdentifier ?: property),
        "$name is $kind. $owner holds no mutable state: derive the value from the input of each call, or name the property under allowedProperties as a cache.",
      ),
    )
  }

  /** What makes [property] mutable, or null when it is a `val` of an immutable type. */
  private fun mutableKindOf(property: KtCallableDeclaration): String? {
    val isVar: Boolean = when (property) {
      is KtProperty -> property.isVar
      is KtParameter -> property.isMutable
      else -> false
    }
    if (isVar) return "a var"

    val mutableType: String = analyze(property) {
      val type: KaType = property.returnType
      (listOf(type) + type.allSupertypes).firstNotNullOfOrNull { it.fqString()?.takeIf(::isMutableTypeName) }
    } ?: return null
    return "a val of the mutable type $mutableType"
  }

  private fun KaType.fqString(): String? {
    return (this as? KaClassType)?.classId?.asFqNameString()
  }

  companion object {
    /** The mutable collection interfaces, which every mutable collection class, Java's included, implements, and the other mutable containers. */
    val MutableContainerTypes: Set<String> = setOf(
      "kotlin.collections.MutableIterable",
      "kotlin.collections.MutableMap",
      "kotlin.Array",
      "kotlin.BooleanArray",
      "kotlin.ByteArray",
      "kotlin.CharArray",
      "kotlin.ShortArray",
      "kotlin.IntArray",
      "kotlin.LongArray",
      "kotlin.FloatArray",
      "kotlin.DoubleArray",
      "kotlinx.coroutines.flow.MutableStateFlow",
      "kotlinx.coroutines.flow.MutableSharedFlow",
      "kotlinx.coroutines.channels.SendChannel",
      "java.lang.ThreadLocal",
      "java.lang.StringBuilder",
    )

    /** Packages whose every class is a mutable reference. */
    val MutableReferencePackages: List<String> = listOf(
      "java.util.concurrent.atomic.",
      "kotlin.concurrent.atomics.",
      "kotlinx.atomicfu.",
    )

    fun isMutableTypeName(name: String): Boolean {
      return name in MutableContainerTypes || MutableReferencePackages.any { name.startsWith(it) }
    }
  }
}
