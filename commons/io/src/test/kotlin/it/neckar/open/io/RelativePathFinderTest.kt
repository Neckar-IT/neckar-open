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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

class RelativePathFinderTest {
  @Test
  fun `a target below the base is the path below the base`() {
    assertEquals("stuff/xyz.dat", RelativePathFinder.getRelativePath("/var/data/stuff/xyz.dat", "/var/data/", "/"))
    assertEquals("stuff/xyz.dat", RelativePathFinder.getRelativePath("/var/data/stuff/xyz.dat/", "/var/data", "/"))
  }

  @Test
  fun `a target beside the base climbs to the common parent`() {
    assertEquals("../../b/c", RelativePathFinder.getRelativePath("/a/b/c", "/a/x/y/", "/"))
    assertEquals("../../b", RelativePathFinder.getRelativePath("/a/b/", "/a/x/y/", "/"))
    assertEquals("../../../a", RelativePathFinder.getRelativePath("/a", "/other/a/b", "/"))
    assertEquals(
      "../../../../../../repository/10/6d775ae5/data.CR2",
      RelativePathFinder.getRelativePath("/media/fotos/collustra/repository/10/6d775ae5/data.CR2", "/media/fotos/collustra/links/by-date/UTC/2009/05/20", "/"),
    )
  }

  @Test
  fun `a target above the base is a chain of parent steps`() {
    assertEquals(".", RelativePathFinder.getRelativePath("/a", "/a", "/"))
    assertEquals("..", RelativePathFinder.getRelativePath("/a", "/a/b", "/"))
    assertEquals("../../..", RelativePathFinder.getRelativePath("/a", "/a/b/c/d", "/"))
  }

  @Test
  fun `Windows paths use the backslash`() {
    assertEquals("..\\..\\..\\a", RelativePathFinder.getRelativePath("C:\\tmp\\a", "C:\\tmp\\other\\a\\b", "\\"))
    assertEquals("..\\..\\..\\referenced", RelativePathFinder.getRelativePath("C:\\tmp\\referenced\\", "C:\\tmp\\356406\\a\\b", "\\"))
  }

  @Test
  fun `files resolve with the platform separator`() {
    assertEquals(File("../../b/c"), RelativePathFinder.getRelativePath(File("/a/b/c"), File("/a/x/y")))
  }
}
