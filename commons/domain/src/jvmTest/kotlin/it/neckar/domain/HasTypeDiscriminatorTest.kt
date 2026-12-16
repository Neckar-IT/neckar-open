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
package it.neckar.domain

import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.serialization.roundTrip
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test

/**
 * Proves the recommended usage of [HasTypeDiscriminator]: a discriminator computed in the
 * sealed base class has no backing field and stays out of the JSON next to the "type" field.
 */
class HasTypeDiscriminatorTest {
  private enum class PaymentType {
    CreditCard,
    BankTransfer,
  }

  @Serializable
  private sealed class Payment : HasTypeDiscriminator<PaymentType> {
    abstract val amount: Double

    override val typeDiscriminator: PaymentType
      get() = when (this) {
        is CreditCard -> PaymentType.CreditCard
        is BankTransfer -> PaymentType.BankTransfer
      }

    @Serializable
    @SerialName("CreditCard")
    data class CreditCard(
      override val amount: Double,
      val cardNumber: String
    ) : Payment()

    @Serializable
    @SerialName("BankTransfer")
    data class BankTransfer(
      override val amount: Double,
      val iban: String
    ) : Payment()
  }

  @Test
  fun testComputedDiscriminatorIsNotSerialized() {
    val payment: Payment = Payment.CreditCard(100.0, "1234-5678")

    roundTrip(payment, Payment.serializer(), encoder = JsonFormat.WithDefaultsPretty) {
      //language=JSON
      $$"""
        {
          "type" : "CreditCard",
          "amount" : 100.0,
          "cardNumber" : "1234-5678"
        }
      """.trimIndent()
    }
  }
}
