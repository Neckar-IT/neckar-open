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
import it.neckar.user.rest.views.MemberView
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response for `PUT api/tenant/members/{userId}/role`.
 *
 * Each rejection of the role hierarchy (modifying self, the Owner, or — as an Admin — another Admin or granting Admin) is a bad variant.
 */
@Serializable
sealed interface ChangeMemberRoleResponse : RestResponse<MemberView> {

  @Serializable
  @SerialName("good")
  data class Good(override val data: MemberView) : ChangeMemberRoleResponse, RestResponse.GoodResponse<MemberView>

  @Serializable
  @SerialName("bad/NotFound")
  data object NotFound : ChangeMemberRoleResponse, RestResponse.BadResponse<MemberView>

  /**
   * The caller named their own user.
   */
  @Serializable
  @SerialName("bad/CannotModifySelf")
  data object CannotModifySelf : ChangeMemberRoleResponse, RestResponse.BadResponse<MemberView>

  /**
   * The member is the tenant owner, whose role only an ownership transfer changes.
   */
  @Serializable
  @SerialName("bad/CannotModifyOwner")
  data object CannotModifyOwner : ChangeMemberRoleResponse, RestResponse.BadResponse<MemberView>

  /**
   * The caller's role ranks too low for the change: an Admin changing another Admin or granting the Admin role.
   */
  @Serializable
  @SerialName("bad/Forbidden")
  data object Forbidden : ChangeMemberRoleResponse, RestResponse.BadResponse<MemberView>

  companion object {
    fun good(data: MemberView): ChangeMemberRoleResponse = Good(data)
    fun notFound(): ChangeMemberRoleResponse = NotFound
    fun cannotModifySelf(): ChangeMemberRoleResponse = CannotModifySelf
    fun cannotModifyOwner(): ChangeMemberRoleResponse = CannotModifyOwner
    fun forbidden(): ChangeMemberRoleResponse = Forbidden
  }
}
