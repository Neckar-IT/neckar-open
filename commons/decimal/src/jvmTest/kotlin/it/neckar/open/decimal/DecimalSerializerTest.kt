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

import it.neckar.open.kotlin.lang.Precision
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.AbstractEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import org.bson.BsonDecimal128
import org.bson.BsonDocument
import org.bson.BsonDocumentReader
import org.bson.BsonDocumentWriter
import org.bson.BsonDouble
import org.bson.codecs.DecoderContext
import org.bson.codecs.EncoderContext
import org.bson.codecs.kotlinx.KotlinSerializerCodec
import org.bson.types.Decimal128
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecimalSerializerTest {
  @Serializable
  private data class Rate(val rate: Decimal)

  @Test
  fun `a decimal is written as a JSON number with its exact digits`() {
    assertEquals("""{"rate":9.975}""", Json.encodeToString(Rate(Decimal("9.975"))))
    assertEquals("""{"rate":19.00}""", Json.encodeToString(Rate(Decimal("19.00"))))
    assertEquals("""{"rate":-0.000000000000000001}""", Json.encodeToString(Rate(Decimal("-0.000000000000000001"))))
  }

  @Test
  fun `a decimal is read from the number text with its precision`() {
    val decimal: Decimal = Json.decodeFromString<Rate>("""{"rate":19.00}""").rate
    assertEquals(Precision.Hundredths, decimal.precision)
    assertEquals(Decimal("19"), decimal)
    assertEquals(Decimal("922337203.6854775807"), Json.decodeFromString<Rate>("""{"rate":922337203.6854775807}""").rate)
  }

  @Test
  fun `a string or a number in exponent notation fails the decoding`() {
    assertFailsWith<SerializationException> { Json.decodeFromString<Rate>("""{"rate":"19"}""") }
    assertFailsWith<SerializationException> { Json.decodeFromString<Rate>("""{"rate":1e2}""") }
  }

  private val codec = KotlinSerializerCodec.create<Rate>() ?: error("No codec for Rate")

  private fun Rate.toBson(): BsonDocument = BsonDocument().also { document ->
    codec.encode(BsonDocumentWriter(document), this, EncoderContext.builder().build())
  }

  private fun BsonDocument.toRate(): Rate = codec.decode(BsonDocumentReader(this), DecoderContext.builder().build())

  @Test
  fun `BSON holds a decimal as Decimal128 with its exact digits`() {
    val document = Rate(Decimal("19.00")).toBson()
    assertEquals(BsonDecimal128(Decimal128.parse("19.00")), document["rate"])
    assertEquals("19.00", document.toRate().rate.toString())
    assertEquals("-922337203.6854775807", Rate(Decimal("-922337203.6854775807")).toBson().toRate().rate.toString())
  }

  @Test
  fun `BSON fails on a double or a Decimal128 beyond the range`() {
    assertFailsWith<SerializationException> { BsonDocument("rate", BsonDouble(19.0)).toRate() }
    assertFailsWith<SerializationException> { BsonDocument("rate", BsonDecimal128(Decimal128.parse("0.0000000000000000001"))).toRate() }
    assertFailsWith<SerializationException> { BsonDocument("rate", BsonDecimal128(Decimal128.parse("9223372036854775808"))).toRate() }
  }

  /** Stands for a format that is neither JSON nor BSON. */
  private class TextEncoder : AbstractEncoder() {
    var written: String? = null
    override val serializersModule: SerializersModule = EmptySerializersModule()
    override fun encodeString(value: String) {
      written = value
    }
  }

  private class TextDecoder(private val value: String) : AbstractDecoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()
    override fun decodeElementIndex(descriptor: SerialDescriptor): Int = 0
    override fun decodeString(): String = value
  }

  @Test
  fun `another format holds the exact text with trailing zeros`() {
    val encoder = TextEncoder()
    DecimalSerializer.serialize(encoder, Decimal("19.00"))
    assertEquals("19.00", encoder.written)
    val decimal = DecimalSerializer.deserialize(TextDecoder("0.9410"))
    assertEquals("0.9410", decimal.toString())
    assertFailsWith<SerializationException> { DecimalSerializer.deserialize(TextDecoder("19 %")) }
  }
}
