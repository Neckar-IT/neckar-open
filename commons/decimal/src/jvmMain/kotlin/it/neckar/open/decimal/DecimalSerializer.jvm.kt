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

import kotlinx.serialization.SerializationException
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.bson.BsonDecimal128
import org.bson.BsonType
import org.bson.codecs.kotlinx.BsonDecoder
import org.bson.codecs.kotlinx.BsonEncoder
import org.bson.types.Decimal128

/** BSON holds a [Decimal] as `Decimal128`: a number in MongoDB that keeps every digit, `19.00` included. */
internal actual fun encodeNativeDecimal(encoder: Encoder, value: Decimal): Boolean {
  if (encoder !is BsonEncoder) return false
  encoder.encodeBsonValue(BsonDecimal128(Decimal128(value.toJavaBigDecimal())))
  return true
}

internal actual fun decodeNativeDecimal(decoder: Decoder): Decimal? {
  if (decoder !is BsonDecoder) return null
  val bsonValue = decoder.decodeBsonValue()
  if (bsonValue.bsonType != BsonType.DECIMAL128) throw SerializationException("Expected a Decimal128 for a decimal but found ${bsonValue.bsonType}")
  val decimal128: Decimal128 = bsonValue.asDecimal128().value
  return try {
    decimal128.bigDecimalValue().toDecimal()
  } catch (exception: ArithmeticException) {
    throw SerializationException("Decimal128 <$decimal128> exceeds the range of a decimal", exception)
  } catch (exception: IllegalArgumentException) {
    throw SerializationException("Decimal128 <$decimal128> exceeds the range of a decimal", exception)
  }
}
