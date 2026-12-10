import it.neckar.projects.project

plugins {
  kotlinxSerialization
}

description = "Value classes of git: the full and the short commit hash; build-logic/git compiles these sources for the build as well."

kotlin {
  sourceSets {
    commonMain {
      dependencies {
        // build-logic resolves no project of this build: a dependency on one breaks build-logic/git.
        api(libs.kotlinx.serialization.core)
      }
    }
  }
}
