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
import it.neckar.open.kotlin.serializers.JsonPath
import it.neckar.open.serialization.atPath
import it.neckar.open.serialization.isOpenApiEqualTo
import it.neckar.rest.openapi.documentation.DocumentationProvider
import it.neckar.rest.openapi.dsl.openApiRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test

/**
 * A nullable class property is a `oneOf` of the class reference and `null`.
 */
class OpenApiNullableReferenceTypesTest {
  @Serializable
  private data class Address(
    val street: String,
  )

  @Serializable
  private data class Person(
    val address: Address?,
  )

  @Serializable
  private data class Company(
    val headquarters: Address?,
    val ceo: Person,
  )

  @Test
  fun testNullableReferences() {
    val route = openApiRoute("/api/company", HttpMethod.Get, emptyList()) {
      response("Get company") {
        statusCode = HttpStatusCode.OK
        body<Company> {
          example("Minimal", Company(null, Person(null)))
        }
      }
    }

    val json = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.None).generate(listOf(route), additionalTypes = emptyList(), metaData = OpenApiMetaData.default)

    assertThat(json.jsonObject.atPath(JsonPath("components", "schemas"))).isOpenApiEqualTo(
      //language=JSON
      $$"""
        {
          "OpenApiNullableReferenceTypesTest.Company" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.OpenApiNullableReferenceTypesTest.Company",
            "properties" : {
              "headquarters" : {
                "oneOf" : [ {
                  "$ref" : "#/components/schemas/OpenApiNullableReferenceTypesTest.Address"
                }, {
                  "type" : "null"
                } ]
              },
              "ceo" : {
                "$ref" : "#/components/schemas/OpenApiNullableReferenceTypesTest.Person"
              }
            },
            "required" : [ "headquarters", "ceo" ]
          },
          "OpenApiNullableReferenceTypesTest.Person" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.OpenApiNullableReferenceTypesTest.Person",
            "properties" : {
              "address" : {
                "oneOf" : [ {
                  "$ref" : "#/components/schemas/OpenApiNullableReferenceTypesTest.Address"
                }, {
                  "type" : "null"
                } ]
              }
            },
            "required" : [ "address" ]
          },
          "OpenApiNullableReferenceTypesTest.Address" : {
            "type" : "object",
            "x-source-kotlin-type" : "it.neckar.rest.openapi.OpenApiNullableReferenceTypesTest.Address",
            "properties" : {
              "street" : {
                "type" : "string"
              }
            },
            "required" : [ "street" ]
          }
        }
      """.trimIndent()
    )
  }
}
