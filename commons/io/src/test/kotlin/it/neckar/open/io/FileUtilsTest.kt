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
package it.neckar.open.io

import assertk.*
import assertk.assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileUtilsTest {
  @Test
  fun `writeTextWithRename writes the text`(@TempDir folder: File) {
    val file = File(folder, "myFile")
    file.writeTextWithRename("Content")
    assertThat(file.readText()).isEqualTo("Content")
  }

  @Test
  fun `writeBytesWithRename writes the bytes`(@TempDir folder: File) {
    val file = File(folder, "myFile")
    file.writeBytesWithRename(byteArrayOf(1, 2, 3))
    assertThat(file.readBytes()).isEqualTo(byteArrayOf(1, 2, 3))
  }

  @Test
  fun `replaceDirWithRename replaces the directory and removes the backup`(@TempDir baseDirectory: File) {
    val source = File(baseDirectory, "dirName.new").apply { mkdirs() }
    File(source, "middle/low").apply { parentFile.mkdirs() }.writeText("ContentSource")
    val target = File(baseDirectory, "dirName")
    File(target, "middle2").mkdirs()

    target.replaceDirWithRename(source)

    assertThat(File(target, "middle/low").readText()).isEqualTo("ContentSource")
    assertThat(File(target, "middle2").exists()).isFalse()
    assertThat(baseDirectory.list()!!.toList()).containsExactly("dirName")
  }
}
