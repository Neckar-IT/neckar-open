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
package it.neckar.financial.currency

import it.neckar.open.annotations.GermanTerm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The VAT category of a line, a code of UNTDID 5305 as EN 16931 restricts it (BT-151, BT-118); each category fixes its rate.
 */
@Serializable
@GermanTerm("Umsatzsteuerkategorie")
sealed interface VatCategory {
  /** The code of UNTDID 5305: `S`, `Z`, `E`, `AE`, `K`, `G`, `O`, `L`, `M` */
  val code: String

  /** The rate the category taxes with; zero for every category without a rate of its own */
  val rate: VatRate

  /** `S`: the rate of the country, above zero (BR-S-05) */
  @Serializable
  @SerialName("S")
  data class StandardRate(override val rate: VatRate) : VatCategory {
    init {
      require(rate.basisPoints > 0) { "category S needs a rate above zero, not ${rate.vat} (BR-S-05)" }
    }

    override val code: String
      get() = "S"
  }

  /** `Z`: taxable at the rate zero, such as a photovoltaic system under § 12 Abs. 3 UStG */
  @Serializable
  @SerialName("Z")
  data object ZeroRated : VatCategory {
    override val code: String
      get() = "Z"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `E`: exempt from VAT, such as under § 4 UStG */
  @Serializable
  @SerialName("E")
  data object Exempt : VatCategory {
    override val code: String
      get() = "E"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `AE`: the buyer owes the VAT (reverse charge, § 13b UStG) */
  @Serializable
  @SerialName("AE")
  data object ReverseCharge : VatCategory {
    override val code: String
      get() = "AE"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `K`: an intra-community supply to a buyer in another member state */
  @Serializable
  @SerialName("K")
  data object IntraCommunitySupply : VatCategory {
    override val code: String
      get() = "K"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `G`: an export outside the European Union */
  @Serializable
  @SerialName("G")
  data object Export : VatCategory {
    override val code: String
      get() = "G"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `O`: a service outside the scope of VAT */
  @Serializable
  @SerialName("O")
  data object OutsideScope : VatCategory {
    override val code: String
      get() = "O"
    override val rate: VatRate
      get() = VatRate.Zero
  }

  /** `L`: the IGIC of the Canary Islands */
  @Serializable
  @SerialName("L")
  data class CanaryIslands(override val rate: VatRate) : VatCategory {
    override val code: String
      get() = "L"
  }

  /** `M`: the IPSI of Ceuta and Melilla */
  @Serializable
  @SerialName("M")
  data class CeutaMelilla(override val rate: VatRate) : VatCategory {
    override val code: String
      get() = "M"
  }

  companion object {
    /**
     * The category of a domestic rate for data that holds only a rate: zero is [ZeroRated], every other rate [StandardRate].
     * An exempt or reverse-charge line holds its category itself, never a rate.
     */
    fun ofDomesticRate(rate: VatRate): VatCategory = if (rate.basisPoints == 0) ZeroRated else StandardRate(rate)
  }

  /**
   * Whether a document taxed in this category states why it carries no VAT (BR-E-10, BR-AE-10, BR-IC-10, BR-G-10, BR-O-10).
   * The reason belongs to the breakdown of the category (BG-23), never to a line: a document has one breakdown per exempt category (BR-E-01).
   */
  val requiresExemptionReason: Boolean
    get() = when (this) {
      is StandardRate, ZeroRated, is CanaryIslands, is CeutaMelilla -> false
      Exempt, ReverseCharge, IntraCommunitySupply, Export, OutsideScope -> true
    }
}

/**
 * Why the lines of an exempt category carry no VAT: the text (BT-120) or the code of the VATEX list (BT-121), at least one of both.
 */
@Serializable
@GermanTerm("Befreiungsgrund")
data class VatExemptionReason(
  /** `Steuerfreie innergemeinschaftliche Lieferung` */
  val text: String? = null,
  /** `VATEX-EU-IC` */
  val code: VatExemptionReasonCode? = null,
) {
  init {
    require(text != null || code != null) { "an exemption reason needs a text or a code" }
    require(text == null || text.isNotBlank()) { "the text of an exemption reason is blank" }
  }
}

/**
 * A code of the VATEX code list of the CEF eInvoicing: `VATEX-EU-IC`, `VATEX-EU-AE`.
 */
@Serializable
@kotlin.jvm.JvmInline
value class VatExemptionReasonCode(val value: String) {
  init {
    require(value.startsWith("VATEX-")) { "$value is no code of the VATEX list" }
  }

  override fun toString(): String {
    return value
  }
}
