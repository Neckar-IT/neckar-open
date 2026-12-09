import it.neckar.gradle.addAnnotationDependencies
import it.neckar.gradle.addKotlinDependencies
import it.neckar.gradle.addKotlinTestDependencies
import it.neckar.projects.Projects
import it.neckar.projects.project

description = """DXF parser - reads header, layers, linetypes, blocks and entities from Autodesk DXF files"""

plugins {
  kotlinMultiPlatform
}

kotlin {
  addAnnotationDependencies(project)
  addKotlinDependencies(project)
  addKotlinTestDependencies(project)

  sourceSets {
    commonMain {
      dependencies {
      }
    }

    commonTest {
      dependencies {
        implementation(project(Projects.open.commons.kotlinLang))
      }
    }
  }
}
