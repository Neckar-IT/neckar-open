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
package it.neckar.rest.openapi

import assertk.*
import io.ktor.http.*
import it.neckar.open.serialization.isJsonEqualTo
import it.neckar.rest.RestResponse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test
import it.neckar.rest.openapi.documentation.DocumentationProvider
import it.neckar.rest.openapi.dsl.OpenApiRouteBuilder
import it.neckar.rest.openapi.dsl.build

class SummaryResponseTest {
  @Test
  fun testEmpty() {
    val json = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generate(emptyList(), additionalTypes = emptyList(), metaData = OpenApiMetaData.default)

    assertThat(json).isJsonEqualTo(
      //language=JSON
      """
        {
          "openapi" : "3.1.0",
            "info" : {
            "title" : "REST API",
            "description" : "REST API",
            "version" : "1.0.0"
          },
          "servers" : [ ],
          "paths" : { },
          "security" : [ {
    "bearerAuth" : [ ]
  } ],
  "components" : {
            "securitySchemes" : {
              "bearerAuth" : {
                "type" : "http",
                "scheme" : "bearer",
                "bearerFormat" : "JWT"
              }
            },
            "schemas" : { }
          }
        }
      """.trimIndent()
    )
  }

  @Test
  fun testPlainRestResponseGetsTheDefaultDescriptionAndNoParameters() {
    val route = OpenApiRouteBuilder("/test", HttpMethod.Get, emptyList(), sourceInformation = null).apply {
      summary = "summary on route"
      responding<MyRestResponse> {
        noExamples()
      }
    }.build()

    val json = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generateRouteDetails(route)

    assertThat(json).isJsonEqualTo(
      //language=JSON
      $$"""
        {
          "summary" : "summary on route",
          "operationId" : "GetTest",
          "x-category" : "default",
          "parameters" : [ ],
          "responses" : {
            "200" : {
              "description" : "Responds with Good or Bad types",
              "content" : {
                "application/json" : {
                  "schema" : {
                    "$ref" : "#/components/schemas/SummaryResponseTest.MyRestResponse"
                  }
                }
              }
            }
          }
        }
      """.trimIndent()
    )
  }

  @Serializable
  sealed interface MyRestResponse : RestResponse<String> {
    @Serializable
    @SerialName("good")
    data class Good(override val data: String) : MyRestResponse, RestResponse.GoodResponse<String>

    @Serializable
    @SerialName("bad/Failed")
    data object Failed : MyRestResponse, RestResponse.BadResponse<String>
  }
}
