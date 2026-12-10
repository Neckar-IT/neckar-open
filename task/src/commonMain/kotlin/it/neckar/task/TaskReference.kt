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
package it.neckar.task

import it.neckar.open.annotations.CrossLayer
import it.neckar.open.kotlin.lang.ValueClassString
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * Points a task at a node of a product's document: the [root] entity, the [path] to an embedded object or row inside it,
 * and optionally the lifecycle [state] of that node.
 *
 * Names and keys are text, because this module knows no entity of a product; the product checks that they exist.
 * [toString] writes the reference as one line, such as `PvProjectConfiguration/3b9d0f62-…/gridAssessment#registration=Requested`, which [parse] reads.
 */
@CrossLayer("A value without identity embedded unchanged in every task document of the Mongo collection `tasks`, with no domain behaviour beyond its names")
@Serializable
data class TaskReference(
  val root: Root,
  val path: List<PathSegment> = emptyList(),
  val state: LifecycleStateReference? = null,
) {

  override fun toString(): String = buildString {
    append(root)
    path.forEach { append(PathSeparator).append(it) }
    state?.let { append(StateSeparator).append(it.axis).append(StateValueSeparator).append(it.state) }
  }

  /** The entity in its own collection that holds the referenced node. */
  @CrossLayer("Part of TaskReference, which is embedded unchanged in every task document of the Mongo collection `tasks`")
  @Serializable
  data class Root(
    val entityType: EntityType,
    val entityId: EntityId,
  ) {
    override fun toString(): String = "$entityType$PathSeparator$entityId"
  }

  /**
   * One step from a node to an embedded object: the [property] alone for a single embedded object, such as `summary`,
   * and with a [key] for one row of an embedded list, such as the id of an edition or the variant of a workflow step.
   */
  @CrossLayer("Part of TaskReference, which is embedded unchanged in every task document of the Mongo collection `tasks`")
  @Serializable
  data class PathSegment(
    val property: PropertyName,
    val key: RowKey? = null,
  ) {
    override fun toString(): String = key?.let { "$property$KeyStart$it$KeyEnd" } ?: property.value

    companion object {
      fun parse(text: String): PathSegment {
        if (text.endsWith(KeyEnd).not()) {
          return PathSegment(PropertyName(text))
        }
        return PathSegment(PropertyName(text.substringBefore(KeyStart)), RowKey(text.substringAfter(KeyStart).removeSuffix(KeyEnd.toString())))
      }
    }
  }

  /** The spec name of the root entity, such as `PvProjectConfiguration`. */
  @Serializable
  @JvmInline
  value class EntityType(override val value: String) : ValueClassString {
    init {
      requireReferenceName(value, "Entity type")
    }

    override fun toString(): String = value
  }

  @Serializable
  @JvmInline
  value class EntityId(override val value: String) : ValueClassString {
    init {
      requireReferenceName(value, "Entity id")
    }

    override fun toString(): String = value
  }

  /** The spec name of a property that embeds an object or a list, such as `gridAssessment`. */
  @Serializable
  @JvmInline
  value class PropertyName(override val value: String) : ValueClassString {
    init {
      requireReferenceName(value, "Property name")
    }

    override fun toString(): String = value
  }

  /** What tells one row of an embedded list from the others: its id or, for a list with at most one row per variant, the variant. */
  @Serializable
  @JvmInline
  value class RowKey(override val value: String) : ValueClassString {
    init {
      requireReferenceName(value, "Row key")
    }

    override fun toString(): String = value
  }

  companion object {
    const val PathSeparator: Char = '/'
    const val StateSeparator: Char = '#'
    const val StateValueSeparator: Char = '='
    const val KeyStart: Char = '['
    const val KeyEnd: Char = ']'

    /** The characters that separate the parts of the one-line form, and that no name or key contains. */
    val ReservedCharacters: Set<Char> = setOf(PathSeparator, StateSeparator, StateValueSeparator, KeyStart, KeyEnd)

    /** Reads the one-line form that [toString] writes. */
    fun parse(text: String): TaskReference {
      val nodeText: String = text.substringBefore(StateSeparator)
      val state: LifecycleStateReference? = if (StateSeparator in text) parseState(text.substringAfter(StateSeparator)) else null
      val parts: List<String> = nodeText.split(PathSeparator)
      require(parts.size >= 2) { "Task reference <$text> must start with an entity type and an entity id" }
      return TaskReference(
        root = Root(EntityType(parts[0]), EntityId(parts[1])),
        path = parts.drop(2).map { PathSegment.parse(it) },
        state = state,
      )
    }

    private fun parseState(text: String): LifecycleStateReference {
      val parts: List<String> = text.split(StateValueSeparator)
      require(parts.size == 2) { "Lifecycle state <$text> must be an axis and a state separated by <$StateValueSeparator>" }
      return LifecycleStateReference(LifecycleStateReference.Axis(parts[0]), LifecycleStateReference.State(parts[1]))
    }
  }
}

/** A name or key of a task reference is not blank and contains none of [TaskReference.ReservedCharacters], so that [TaskReference.parse] reads every reference back. */
internal fun requireReferenceName(value: String, description: String) {
  require(value.isNotBlank()) { "$description must not be blank" }
  require(value.none { it in TaskReference.ReservedCharacters }) { "$description <$value> must not contain any of ${TaskReference.ReservedCharacters}" }
}
