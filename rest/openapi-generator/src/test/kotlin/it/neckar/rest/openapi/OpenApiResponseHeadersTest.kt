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

import assertk.assertThat
import io.ktor.http.HttpMethod
import it.neckar.open.kotlin.serializers.JsonPath
import it.neckar.open.serialization.atPath
import it.neckar.open.serialization.isJsonEqualTo
import it.neckar.rest.openapi.documentation.DocumentationProvider
import it.neckar.rest.openapi.dsl.OpenApiHeaderBuilder
import it.neckar.rest.openapi.dsl.openApiRoute
import it.neckar.rest.openapi.schema.SchemaDescriptor
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test
import kotlin.reflect.typeOf

class OpenApiResponseHeadersTest {
  @Serializable
  private data class SimpleResponse(
    val message: String,
  )

  @Test
  fun `each response header appears with description, schema type and examples`() {
    val route = openApiRoute("/api/export", HttpMethod.Get, emptyList()) {
      response("Export with headers") {
        body<SimpleResponse> {
          noExamples()
        }
        header(
          OpenApiHeaderBuilder<String>("X-Request-Id", SchemaDescriptor.NativePrimitiveSchema(typeOf<String>())).apply {
            description = "Unique request identifier"
            example("Example", "3f2c")
          }
        )
        header(
          OpenApiHeaderBuilder<Int>("X-Total-Count", SchemaDescriptor.NativePrimitiveSchema(typeOf<Int>())).apply {
            description = "Total number of items"
            example("Page1", 1)
          }
        )
        header(
          OpenApiHeaderBuilder<Long>("X-Timestamp", SchemaDescriptor.NativePrimitiveSchema(typeOf<Long>())).apply {
            description = "Response timestamp"
            example("Now", 1737363600000L)
          }
        )
        header(
          OpenApiHeaderBuilder<Boolean>("X-Has-More", SchemaDescriptor.NativePrimitiveSchema(typeOf<Boolean>())).apply {
            description = "Indicates if more data is available"
            example("True", true)
          }
        )
      }
    }

    val routeDetails = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generateRouteDetails(route).jsonObject

    assertThat(routeDetails.atPath(JsonPath("responses", "200", "headers"))).isJsonEqualTo(
      //language=JSON
      """
        {
          "X-Request-Id" : {
            "description" : "Unique request identifier",
            "schema" : {
              "type" : "string",
              "x-source-kotlin-type" : "kotlin.String"
            },
            "examples" : {
              "Example" : {
                "value" : "3f2c"
              }
            }
          },
          "X-Total-Count" : {
            "description" : "Total number of items",
            "schema" : {
              "type" : "integer",
              "x-source-kotlin-type" : "kotlin.Int"
            },
            "examples" : {
              "Page1" : {
                "value" : 1
              }
            }
          },
          "X-Timestamp" : {
            "description" : "Response timestamp",
            "schema" : {
              "type" : "integer",
              "format" : "int64",
              "x-source-kotlin-type" : "kotlin.Long"
            },
            "examples" : {
              "Now" : {
                "value" : 1737363600000
              }
            }
          },
          "X-Has-More" : {
            "description" : "Indicates if more data is available",
            "schema" : {
              "type" : "boolean",
              "x-source-kotlin-type" : "kotlin.Boolean"
            },
            "examples" : {
              "True" : {
                "value" : true
              }
            }
          }
        }
      """.trimIndent()
    )
  }
}
