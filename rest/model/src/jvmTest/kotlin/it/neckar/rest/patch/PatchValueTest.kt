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
package it.neckar.rest.patch

import assertk.*
import assertk.assertions.*
import it.neckar.open.http.Url
import it.neckar.open.kotlin.serializers.JsonFormat
import it.neckar.open.serialization.roundTrip
import it.neckar.rest.patch.PatchValue.Delete
import it.neckar.rest.patch.PatchValue.Keep
import it.neckar.rest.patch.PatchValue.Update
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test

class PatchValueTest {
  private val json = JsonFormat.WirePretty

  private val avatarDataUrl = Url.DataScheme("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")

  @Serializable
  private data class UserPatch(
    val name: PatchValue<String> = Keep,
    val age: PatchValue<Int> = Keep,
    val email: PatchValue<String> = Keep,
  )

  /**
   * Example PATCH request for updating a user profile with name and avatar image.
   */
  @Serializable
  private data class UserProfilePatchRequest(
    val displayName: PatchValue<String> = Keep,
    val avatarImage: PatchValue<Url.DataScheme> = Keep,
  )

  @Test
  fun `encoding a Keep is refused, so no reader takes it for a Delete`() {
    val encodingDefaults = JsonFormat.WithDefaults

    assertFailure { encodingDefaults.encodeToString(UserPatch()) }
      .messageContains("Cannot serialize PatchValue.Keep, which stands for an absent field")
  }

  @Test
  fun `getValueOr with Update`() {
    val patch: PatchValue<String> = Update("new")
    assertThat(patch.getValueOr("old")).isEqualTo("new")
    assertThat(patch.getValueOr(null)).isEqualTo("new")
  }

  @Test
  fun `getValueOr with Keep`() {
    val patch: PatchValue<String> = Keep
    assertThat(patch.getValueOr("old")).isEqualTo("old")
    assertThat(patch.getValueOr(null)).isNull()
  }

  @Test
  fun `getValueOr with Delete`() {
    val patch: PatchValue<String> = Delete
    assertThat(patch.getValueOr("old")).isNull()
    assertThat(patch.getValueOr(null)).isNull()
  }

  @Test
  fun `valueOrNull returns value for Update`() {
    val patch: PatchValue<String> = Update("value")
    assertThat(patch.valueOrNull()).isEqualTo("value")
  }

  @Test
  fun `valueOrNull returns null for Keep and Delete`() {
    assertThat((Keep as PatchValue<String>).valueOrNull()).isNull()
    assertThat((Delete as PatchValue<String>).valueOrNull()).isNull()
  }

  @Test
  fun `wouldChange detects changes correctly`() {
    assertThat(Update("new").wouldChange("old")).isTrue()
    assertThat(Update("same").wouldChange("same")).isFalse()
    assertThat((Keep as PatchValue<String>).wouldChange("any")).isFalse()
    assertThat((Delete as PatchValue<String>).wouldChange("value")).isTrue()
    assertThat((Delete as PatchValue<String>).wouldChange(null)).isFalse()
  }

  @Test
  fun `companion factory methods`() {
    assertThat(PatchValue.update("test")).isEqualTo(Update("test"))
    assertThat(PatchValue.keep<String>()).isEqualTo(Keep)
    assertThat(PatchValue.delete<String>()).isEqualTo(Delete)
    assertThat(PatchValue.fromNullable("value")).isEqualTo(Update("value"))
    assertThat(PatchValue.fromNullable<String>(null)).isEqualTo(Delete)
  }

  @Test
  fun `isUpdate, isKeep, isDelete properties`() {
    val update: PatchValue<String> = Update("value")
    val keep: PatchValue<String> = Keep
    val delete: PatchValue<String> = Delete

    assertThat(update.isUpdate).isTrue()
    assertThat(update.isKeep).isFalse()
    assertThat(update.isDelete).isFalse()

    assertThat(keep.isUpdate).isFalse()
    assertThat(keep.isKeep).isTrue()
    assertThat(keep.isDelete).isFalse()

    assertThat(delete.isUpdate).isFalse()
    assertThat(delete.isKeep).isFalse()
    assertThat(delete.isDelete).isTrue()
  }

  @Test
  fun `testJsonRoundtrip - Update, Update`() {
    roundTrip(UserProfilePatchRequest(displayName = Update("John"), avatarImage = Update(avatarDataUrl)), encoder = JsonFormat.WirePretty) {
      //language=JSON
      $$"""
        {
          "displayName" : "John",
          "avatarImage" : "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
        }
      """.trimIndent()
    }
  }

  @Test
  fun `testJsonRoundtrip - Keep, Keep`() {
    roundTrip(UserProfilePatchRequest(displayName = Keep, avatarImage = Keep), encoder = JsonFormat.WirePretty) {
      //language=JSON
      $$"""
        {}
      """.trimIndent()
    }
  }

  @Test
  fun `testJsonRoundtrip - Delete, Delete`() {
    roundTrip(UserProfilePatchRequest(displayName = Delete, avatarImage = Delete), encoder = JsonFormat.WirePretty) {
      //language=JSON
      $$"""
        {
          "displayName" : null,
          "avatarImage" : null
        }
      """.trimIndent()
    }
  }

  @Test
  fun `testJsonRoundtrip - Update, Delete`() {
    roundTrip(UserProfilePatchRequest(displayName = Update("Jane"), avatarImage = Delete), encoder = JsonFormat.WirePretty) {
      //language=JSON
      $$"""
        {
          "displayName" : "Jane",
          "avatarImage" : null
        }
      """.trimIndent()
    }
  }
}
