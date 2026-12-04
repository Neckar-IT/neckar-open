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
package it.neckar.open.serialization

import assertk.*
import assertk.assertions.*
import it.neckar.open.test.utils.JsonUtils
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/**
 * Encodes [objectToSerialize] with [encoder], the `JsonFormat` constant production writes with, and asserts the result
 * equals the JSON from [json], comparing the parsed trees. Returns the encoded JSON.
 */
@IgnorableReturnValue
inline fun <reified T> testSerialization(
  objectToSerialize: T,
  serializer: KSerializer<T> = serializer(),
  encoder: Json,
  //language=JSON
  json: () -> String,
): String {
  return testSerialization(objectToSerialize = objectToSerialize, encoder = encoder, serializer = serializer, json())
}

/**
 * Encodes [objectToSerialize] with [encoder], the `JsonFormat` constant production writes with, asserts the JSON equals
 * [expectedJson], decodes it again and hands both instances to [comparisonCheck]. A null [expectedJson] skips the JSON assertion.
 */
@IgnorableReturnValue
inline fun <reified T> roundTrip(
  objectToSerialize: T,
  serializer: KSerializer<T> = serializer(),
  encoder: Json,
  noinline comparisonCheck: ComparisonCheck<T> = { deserialized, originalObject ->
    assertThat(deserialized).isEqualTo(originalObject)
  },
  expectedJson: String?,
): T {
  return roundTrip(objectToSerialize, serializer, encoder, comparisonCheck) { expectedJson }
}

/**
 * [roundTrip] with the expected JSON from [expectedJsonProvider]; a null value skips the JSON assertion.
 */
@IgnorableReturnValue
inline fun <reified T> roundTrip(
  objectToSerialize: T,
  serializer: KSerializer<T> = serializer(),
  encoder: Json,
  /**
   * Comparison check that is called. Should throw an exception
   */
  noinline comparisonCheck: ComparisonCheck<T> = { deserialized, originalObject ->
    assertThat(deserialized).isEqualTo(originalObject)
  },
  expectedJsonProvider: () -> String?,
): T {
  return _roundTrip(encoder, serializer, objectToSerialize, comparisonCheck, expectedJsonProvider())
}

/**
 * Shared implementation of the [roundTrip] overloads. Public only because a public inline function may not reference
 * private declarations; the leading underscore marks it as nothing to call directly.
 */
@IgnorableReturnValue
@Suppress("FunctionName")
fun <T> _roundTrip(
  encoder: Json,
  serializer: KSerializer<T>,
  objectToSerialize: T,
  comparisonCheck: ComparisonCheck<T>,
  expectedJson: String?,
): T {
  val json = testSerialization(objectToSerialize, encoder, serializer, expectedJson)
  return testDeserialization(encoder, serializer, json, comparisonCheck, objectToSerialize)
}

fun <T> testSerialization(objectToSerialize: T, encoder: Json, serializer: KSerializer<T>, expectedJson: String?): String {
  val json = encoder.encodeToString(serializer, objectToSerialize)

  expectedJson?.let {
    JsonUtils.assertJsonEquals(expectedJson, json)
  }
  return json
}

private fun <T> testDeserialization(encoder: Json, serializer: KSerializer<T>, json: String, comparisonCheck: ComparisonCheck<T>, objectToSerialize: T): T {
  val deserialized = encoder.decodeFromString(serializer, json)
  comparisonCheck(deserialized, objectToSerialize)

  return deserialized
}

/**
 * [value] as [encoder] writes it, for splicing a fixture whose wire form no test states into the expected JSON of a
 * [roundTrip] with the same [encoder]; the comparison of [roundTrip] ignores the indentation the splice leaves.
 */
inline fun <reified T> expectedJsonOf(value: T, encoder: Json): String {
  return encoder.encodeToString(serializer<T>(), value)
}

/**
 * Compares a deserialized instance against the original. Signals failure by throwing — the return value is [Unit],
 * so a check that only returns `false` would pass silently.
 *
 * Override the default (`isEqualTo`) for types whose `equals` cannot see the round trip, e.g. classes without
 * `equals` or fields that are deliberately not serialized.
 */
typealias ComparisonCheck<T> = (deserialized: T, originalObject: T) -> Unit

