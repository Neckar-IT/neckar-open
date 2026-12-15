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
import io.ktor.http.HttpStatusCode
import it.neckar.open.http.UrlParameterName
import it.neckar.open.kotlin.serializers.JsonPath
import it.neckar.open.serialization.atPath
import it.neckar.open.serialization.isOpenApiEqualTo
import it.neckar.rest.openapi.documentation.DocumentationProvider
import it.neckar.rest.openapi.dsl.openApiRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test

// Sealed interfaces for discriminated class tests - must be top-level
@Serializable
internal sealed interface Vehicle {
  @Serializable
  @SerialName("car")
  data class Car(
    val doors: Int,
  ) : Vehicle

  @Serializable
  @SerialName("bike")
  data class Bike(
    val gears: Int,
  ) : Vehicle
}

@Serializable
internal data class Garage(
  val vehicles: List<Vehicle>,
)

class OpenApiSchemaTypesTest {
  @Test
  fun testInlineEnumSchemaGeneration() {
    val route = openApiRoute("/api/status", HttpMethod.Get, emptyList()) {
      request {
        parameterStringWithEnum(UrlParameterName("status"), listOf("active", "inactive", "pending")) {
          description = "Status filter"
        }
      }
      noResponseBody()
    }

    val json = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generate(listOf(route), additionalTypes = emptyList(), metaData = OpenApiMetaData.default)

    val parameter = json.jsonObject.atPath(JsonPath("paths", "/api/status", "get"))["parameters"]!!.jsonArray.single()
    assertThat(parameter).isOpenApiEqualTo(
      //language=JSON
      """
        {
          "name" : "status",
          "in" : "query",
          "required" : false,
          "description" : "Status filter",
          "schema" : {
            "type" : "string",
            "enum" : [ "active", "inactive", "pending" ],
            "x-source-kotlin-type" : "kotlin.String"
          }
        }
      """.trimIndent()
    )
  }

  /**
   * A list of a sealed interface in a request body registers the interface and each subclass as a component.
   */
  @Test
  fun testSealedInterfaceInList() {
    val route = openApiRoute("/api/garage", HttpMethod.Post, emptyList()) {
      requestBody<Garage> {
        example("Mixed", Garage(listOf(Vehicle.Car(4), Vehicle.Bike(21))))
      }
      noResponseBody()
    }

    val json = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generate(listOf(route), additionalTypes = emptyList(), metaData = OpenApiMetaData.default)

    assertThat(json.jsonObject.atPath(JsonPath("components", "schemas"))).isOpenApiEqualTo(
      //language=JSON
      $$"""
        {
          "Garage" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Garage",
            "properties" : {
              "vehicles" : {
                "type" : "array",
                "items" : {
                  "$ref" : "#/components/schemas/Vehicle"
                }
              }
            },
            "required" : [ "vehicles" ]
          },
          "Vehicle" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Vehicle",
            "oneOf" : [ {
              "$ref" : "#/components/schemas/Vehicle.Bike.WithType"
            }, {
              "$ref" : "#/components/schemas/Vehicle.Car.WithType"
            } ],
            "discriminator" : {
              "propertyName" : "type",
              "mapping" : {
                "bike" : "#/components/schemas/Vehicle.Bike.WithType",
                "car" : "#/components/schemas/Vehicle.Car.WithType"
              }
            }
          },
          "Vehicle.Car.WithType" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Vehicle.Car",
            "allOf" : [ {
              "$ref" : "#/components/schemas/Vehicle.Car"
            } ],
            "properties" : {
              "type" : {
                "type" : "string",
                "enum" : [ "car" ]
              }
            },
            "required" : [ "type" ]
          },
          "Vehicle.Car" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Vehicle.Car",
            "properties" : {
              "doors" : {
                "type" : "integer"
              }
            },
            "required" : [ "doors" ]
          },
          "Vehicle.Bike.WithType" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Vehicle.Bike",
            "allOf" : [ {
              "$ref" : "#/components/schemas/Vehicle.Bike"
            } ],
            "properties" : {
              "type" : {
                "type" : "string",
                "enum" : [ "bike" ]
              }
            },
            "required" : [ "type" ]
          },
          "Vehicle.Bike" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.Vehicle.Bike",
            "properties" : {
              "gears" : {
                "type" : "integer"
              }
            },
            "required" : [ "gears" ]
          }
        }
      """.trimIndent()
    )
  }
}
