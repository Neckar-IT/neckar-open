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
package it.neckar.open.decimal

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral

/**
 * Writes a [Decimal] with exactly its digits, trailing zeros included: JSON the number `19.00`, BSON a `Decimal128`
 * `19.00`, every other format the text `"19.00"`. No format reads it through a [Double].
 */
object DecimalSerializer : KSerializer<Decimal> {
  override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("it.neckar.open.decimal.Decimal", PrimitiveKind.DOUBLE)

  override fun serialize(encoder: Encoder, value: Decimal) {
    // First: the BSON encoder of bson-kotlinx is a JsonEncoder too.
    when {
      encodeNativeDecimal(encoder, value) -> Unit
      encoder is JsonEncoder -> encoder.encodeJsonElement(JsonUnquotedLiteral(value.toString()))
      else -> encoder.encodeString(value.toString())
    }
  }

  override fun deserialize(decoder: Decoder): Decimal {
    decodeNativeDecimal(decoder)?.let { return it }
    val text: String = if (decoder is JsonDecoder) {
      val element = decoder.decodeJsonElement()
      if (element !is JsonPrimitive || element.isString) throw SerializationException("Expected a JSON number for a decimal but found <$element>")
      element.content
    } else {
      decoder.decodeString()
    }
    return try {
      Decimal.parse(text)
    } catch (exception: NumberFormatException) {
      throw SerializationException("<$text> is no decimal number", exception)
    }
  }
}

/** Writes [value] as the decimal number type of the format behind [encoder]; false when the platform knows none. */
internal expect fun encodeNativeDecimal(encoder: Encoder, value: Decimal): Boolean

/** Reads a decimal number type of the format behind [decoder]; null when the platform knows none. */
internal expect fun decodeNativeDecimal(decoder: Decoder): Decimal?
