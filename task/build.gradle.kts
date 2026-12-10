import it.neckar.gradle.addAnnotationDependencies
import it.neckar.gradle.addKotlinDependencies
import it.neckar.gradle.addKotlinTestDependencies
import it.neckar.projects.Projects
import it.neckar.projects.project

description = """Task: a piece of work with a title, references to entities, a creator, optionally a due date and one assignee, shared by every product."""

plugins {
  kotlinxSerialization
}

kotlin {
  addAnnotationDependencies(project)
  addKotlinDependencies(project)
  addKotlinTestDependencies(project)

  sourceSets {
    commonMain {
      dependencies {
        api(project(Projects.open.annotations))
        api(project(Projects.open.commons.datetimeMinimal))
        api(project(Projects.open.commons.kotlinLang))
        api(project(Projects.open.commons.kotlinxSerializers))
        api(project(Projects.open.commons.uuid))
        api(project(Projects.open.commons.userId))
        api(project(Projects.open.rest.modelPaging))
        api(project(Projects.open.units.unit))

        implementation(libs.kotlinx.serialization.core)
      }
    }
  }
}
