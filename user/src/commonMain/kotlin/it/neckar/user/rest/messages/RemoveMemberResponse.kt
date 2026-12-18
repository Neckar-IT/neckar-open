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
package it.neckar.user.rest.messages

import it.neckar.rest.RestResponse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response for `DELETE api/tenant/members/{userId}`.
 *
 * Each rejection of the role hierarchy (removing self, the Owner, or — as an Admin — another Admin) is a bad variant.
 */
@Serializable
sealed interface RemoveMemberResponse : RestResponse<Unit> {

  @Serializable
  @SerialName("good")
  data object Good : RemoveMemberResponse, RestResponse.GoodResponse<Unit> {
    override val data: Unit = Unit
  }

  @Serializable
  @SerialName("bad/NotFound")
  data object NotFound : RemoveMemberResponse, RestResponse.BadResponse<Unit>

  /**
   * The caller named their own user.
   */
  @Serializable
  @SerialName("bad/CannotRemoveSelf")
  data object CannotRemoveSelf : RemoveMemberResponse, RestResponse.BadResponse<Unit>

  /**
   * The member is the tenant owner, who stays in the tenant.
   */
  @Serializable
  @SerialName("bad/CannotRemoveOwner")
  data object CannotRemoveOwner : RemoveMemberResponse, RestResponse.BadResponse<Unit>

  /**
   * The caller's role ranks too low for the member, such as an Admin removing another Admin.
   */
  @Serializable
  @SerialName("bad/Forbidden")
  data object Forbidden : RemoveMemberResponse, RestResponse.BadResponse<Unit>

  companion object {
    fun good(): RemoveMemberResponse = Good
    fun notFound(): RemoveMemberResponse = NotFound
    fun cannotRemoveSelf(): RemoveMemberResponse = CannotRemoveSelf
    fun cannotRemoveOwner(): RemoveMemberResponse = CannotRemoveOwner
    fun forbidden(): RemoveMemberResponse = Forbidden
  }
}
