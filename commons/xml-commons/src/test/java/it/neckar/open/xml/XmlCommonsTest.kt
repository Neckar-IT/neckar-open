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
package it.neckar.open.xml

import assertk.*
import assertk.assertions.*
import org.junit.jupiter.api.Test
import org.w3c.dom.Document
import java.io.ByteArrayOutputStream
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import javax.xml.XMLConstants

class XmlCommonsTest {
  private val lineSeparator: String = System.lineSeparator()

  @Test
  fun testFormat() {
    assertThat(XmlCommons.format("")).isEqualTo("")
    assertThat(XmlCommons.format("<xml><a/><b>asdf</b></xml>")).contains(lineSeparator)
  }

  @Test
  fun `out writes the document indented to an OutputStream`() {
    val out = ByteArrayOutputStream()

    XmlCommons.out(rootWithNestedChildren(), out)

    assertThat(out.toString()).isEqualTo(expectedRootWithNestedChildren())
  }

  @Test
  fun `out writes the document indented to a Writer`() {
    val out = StringWriter()

    XmlCommons.out(rootWithNestedChildren(), out)

    assertThat(out.toString()).isEqualTo(expectedRootWithNestedChildren())
  }

  @Test
  fun testParse() {
    val document = XmlCommons.parse("<xml/>".toByteArray(StandardCharsets.UTF_8))
    assertThat(document.documentElement.nodeName).isEqualTo("xml")
  }

  @Test
  fun `unsupported secure processing is reported`() {
    assertUnsupportedOptionIsReported(XMLConstants.FEATURE_SECURE_PROCESSING)
  }

  @Test
  fun `unsupported external DTD restriction is reported`() {
    assertUnsupportedOptionIsReported(XMLConstants.ACCESS_EXTERNAL_DTD)
  }

  @Test
  fun `unsupported external stylesheet restriction is reported`() {
    assertUnsupportedOptionIsReported(XMLConstants.ACCESS_EXTERNAL_STYLESHEET)
  }

  /**
   * Verifies that a transformer factory which does not support [optionName] makes
   * [XmlCommons.createTransformer] fail, naming the option and the factory - instead of returning a
   * transformer the caller believes to be hardened.
   */
  private fun assertUnsupportedOptionIsReported(optionName: String) {
    RejectingTransformerFactory.withRejectedOption(optionName) {
      assertFailure {
        XmlCommons.createTransformer()
      }
        .isInstanceOf<IllegalStateException>()
        .all {
          messageContains(optionName)
          messageContains(RejectingTransformerFactory::class.java.name)
        }
    }
  }

  private fun rootWithNestedChildren(): Document {
    val doc = XmlCommons.documentBuilder.newDocument()
    val root = doc.createElement("root")
    doc.appendChild(root)
    root.appendChild(doc.createElement("child"))
    val child = doc.createElement("child")
    root.appendChild(child)
    child.appendChild(doc.createElement("another"))
    return doc
  }

  private fun expectedRootWithNestedChildren(): String {
    return listOf(
      "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>",
      "<root>",
      "  <child/>",
      "  <child>",
      "    <another/>",
      "  </child>",
      "</root>",
      "",
    ).joinToString(lineSeparator)
  }
}
