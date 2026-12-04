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
package it.neckar.ktor.status

import io.ktor.server.application.ApplicationCall
import kotlin.reflect.KClass

/**
 * The explicit exception classes of a service and their answers (ADL 0261). An explicit class represents exactly one case.
 */
class ExceptionAnswers {
  private val answers: MutableList<ExceptionAnswer<*>> = mutableListOf()

  /**
   * Answers every failure whose decisive exception is a [T]. A second answer for the same class replaces the first.
   */
  inline fun <reified T : Throwable> exception(noinline answer: suspend (call: ApplicationCall, cause: T) -> Unit) {
    exception(T::class, answer)
  }

  fun <T : Throwable> exception(type: KClass<T>, answer: suspend (call: ApplicationCall, cause: T) -> Unit) {
    answers.removeAll { it.type == type }
    answers.add(ExceptionAnswer(type, answer))
  }

  /**
   * The answer for the most specific registered class of [exception], null when no registered class matches.
   */
  fun answerFor(exception: Throwable): ExceptionAnswer<*>? {
    return answers.filter { it.type.isInstance(exception) }.minByOrNull { superclassDistance(exception::class.java, it.type.java) }
  }

  private fun superclassDistance(child: Class<*>, parent: Class<*>): Int {
    return generateSequence(child) { it.superclass }.indexOf(parent).also { distance ->
      check(distance >= 0) { "${parent.name} is no superclass of ${child.name}" }
    }
  }
}

/**
 * Answers a failure whose decisive exception is a [type].
 */
class ExceptionAnswer<T : Throwable>(val type: KClass<T>, private val answer: suspend (call: ApplicationCall, cause: T) -> Unit) {
  suspend fun respond(call: ApplicationCall, exception: Throwable) {
    answer(call, type.java.cast(exception))
  }
}
