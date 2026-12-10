import it.neckar.gradle.addKotlinTestDependencies
import it.neckar.projects.project

description = "Retrying a suspending call with exponential error backoff; build-logic/retrying compiles these sources for the build as well."

kotlin {
  addKotlinTestDependencies(project)

  sourceSets {
    commonMain {
      dependencies {
        // build-logic resolves no project of this build: a dependency on one breaks build-logic/retrying.
        api(libs.kotlinx.coroutines.core)
      }
    }
  }
}
