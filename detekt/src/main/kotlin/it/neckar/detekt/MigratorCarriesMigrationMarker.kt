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
package it.neckar.detekt

import com.intellij.psi.PsiComment
import com.intellij.psi.PsiWhiteSpace
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.RequiresAnalysisApi
import dev.detekt.api.Rule
import org.jetbrains.kotlin.analysis.api.session.analyze
import org.jetbrains.kotlin.analysis.api.symbols.KaClassSymbol
import org.jetbrains.kotlin.analysis.api.symbols.symbol
import org.jetbrains.kotlin.analysis.api.types.allSupertypes
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtUserType
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Requires `// migration: observed-on=<YYYY-MM-DD>` above every class that implements `MongoDbMigrator` (ADL 0276); `checkMigrationMarkerAges` judges its age.
 * An abstract or sealed class is a base and needs none; an anonymous object has no place for the marker and is reported.
 */
class MigratorCarriesMigrationMarker(config: Config) : Rule(
  config,
  description = "A MongoDB migrator carries `// migration: observed-on=<YYYY-MM-DD>` above its declaration, so it can be deleted once it is due (ADL 0276).",
), RequiresAnalysisApi {

  override fun visitClassOrObject(classOrObject: KtClassOrObject) {
    super.visitClassOrObject(classOrObject)
    if (classOrObject is KtClass && classOrObject.isInterface()) return
    if (BaseClassModifiers.any { classOrObject.hasModifier(it) }) return
    // The syntax tree decides a direct supertype; the resolved hierarchy adds a migrator below an own base class.
    val namesMigratorSupertype: Boolean = classOrObject.superTypeListEntries.any { entry ->
      entry.typeReference?.typeElement?.let { it as? KtUserType }?.referencedName in MigratorSupertypeNames
    }
    if (namesMigratorSupertype.not() && extendsMigratorResolved(classOrObject).not()) return

    if (classOrObject is KtObjectDeclaration && classOrObject.isObjectLiteral()) {
      report(Finding(Entity.from(classOrObject), "An anonymous object is a migration without a marker; declare it as a named class with `// migration: observed-on=<YYYY-MM-DD>` (ADL 0276)."))
      return
    }

    val markers: List<MatchResult> = leadingComments(classOrObject).mapNotNull { MarkerPattern.matchEntire(it.text.trim()) }
    val problem: String = when {
      markers.isEmpty() -> "`${classOrObject.name}` is a migration and carries no `// migration: observed-on=<YYYY-MM-DD>` above its declaration (ADL 0276)."
      markers.size > 1 -> "`${classOrObject.name}` carries more than one `// migration:` marker."
      isDate(markers.single().groupValues[1]).not() -> "`${classOrObject.name}`: observed-on=${markers.single().groupValues[1]} is no date YYYY-MM-DD."
      else -> return
    }
    report(Finding(Entity.from(classOrObject.nameIdentifier ?: classOrObject), problem))
  }

  private fun extendsMigratorResolved(classOrObject: KtClassOrObject): Boolean {
    return analyze(classOrObject) {
      val symbol = classOrObject.symbol as? KaClassSymbol ?: return@analyze false
      symbol.superTypes.flatMap { listOf(it) + it.allSupertypes }.any { it.fqString() == MongoDbMigratorFqn }
    }
  }

  /** The comments bound into the declaration before its modifiers, and those directly in front of it. */
  private fun leadingComments(declaration: KtClassOrObject): List<PsiComment> {
    val inside: List<PsiComment> = generateSequence(declaration.firstChild) { it.nextSibling }
      .takeWhile { it is PsiComment || it is PsiWhiteSpace }
      .filterIsInstance<PsiComment>()
      .toList()
    val before: List<PsiComment> = generateSequence(declaration.prevSibling) { it.prevSibling }
      .takeWhile { it is PsiComment || it is PsiWhiteSpace }
      .filterIsInstance<PsiComment>()
      .toList()
    return inside + before
  }

  private fun isDate(text: String): Boolean {
    return try {
      LocalDate.parse(text)
      true
    } catch (_: DateTimeParseException) {
      false
    }
  }

  companion object {
    private val BaseClassModifiers = listOf(KtTokens.ABSTRACT_KEYWORD, KtTokens.SEALED_KEYWORD)

    /** The migrator types of `it.neckar.open.mongodb.migration`: one interface and two abstract bases. */
    val MigratorSupertypeNames: Set<String> = setOf("MongoDbMigrator", "DocumentMigrator", "DropAndRecreateMigrator")

    /** The marker; the day is checked by [isDate], its age by `checkMigrationMarkerAges`. */
    val MarkerPattern: Regex = Regex("""^// migration: observed-on=(\S+)$""")
  }
}
