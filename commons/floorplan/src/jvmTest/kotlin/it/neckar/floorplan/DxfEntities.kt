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
package it.neckar.floorplan

/**
 * Writes the ENTITIES section of a DXF file: room outlines as closed LWPOLYLINE squares, annotations as MTEXT or TEXT.
 */
fun dxfEntities(entities: StringBuilder.() -> Unit): String = buildString {
  appendLine("0"); appendLine("SECTION"); appendLine("2"); appendLine("ENTITIES")
  entities()
  appendLine("0"); appendLine("ENDSEC"); appendLine("0"); appendLine("EOF")
}

fun StringBuilder.appendRoomOutline(layer: String, minX: Double, minY: Double, maxX: Double, maxY: Double) {
  appendLine("0"); appendLine("LWPOLYLINE")
  appendLine("8"); appendLine(layer)
  appendLine("90"); appendLine("4")
  appendLine("70"); appendLine("1")
  appendVertex(minX, minY)
  appendVertex(maxX, minY)
  appendVertex(maxX, maxY)
  appendVertex(minX, maxY)
}

private fun StringBuilder.appendVertex(x: Double, y: Double) {
  appendLine("10"); appendLine(x.toString())
  appendLine("20"); appendLine(y.toString())
}

fun StringBuilder.appendMText(x: Double, y: Double, text: String) {
  appendAnnotation("MTEXT", x, y, text)
}

fun StringBuilder.appendText(x: Double, y: Double, text: String) {
  appendAnnotation("TEXT", x, y, text)
}

private fun StringBuilder.appendAnnotation(type: String, x: Double, y: Double, text: String) {
  appendLine("0"); appendLine(type)
  appendLine("8"); appendLine("00_Text")
  appendLine("10"); appendLine(x.toString())
  appendLine("20"); appendLine(y.toString())
  appendLine("1"); appendLine(text)
}
