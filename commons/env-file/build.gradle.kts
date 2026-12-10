import it.neckar.gradle.addKotlinTestDependencies
import it.neckar.projects.project

description = "Reading a `.env` file and the process environment on the JVM and on Linux; build-logic/env-file compiles these sources for the build as well."

kotlin {
  addKotlinTestDependencies(project)

  sourceSets {
    commonMain {
      dependencies {
        // The file system on every target. `api`, because Path is part of the FileSystemAccess signature every consumer calls.
        // build-logic resolves no project of this build: a dependency on one breaks build-logic/env-file.
        api(libs.kotlinx.io.core)
      }
    }
  }
}
