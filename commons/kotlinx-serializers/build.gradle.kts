import it.neckar.gradle.addKotlinDependencies
import it.neckar.gradle.addKotlinTestDependencies
import it.neckar.projects.Projects
import it.neckar.projects.project

description = """Kotlinx Serialization serializers"""

plugins {
  kotlinxSerialization
}

kotlin {
  addKotlinDependencies(project)
  addKotlinTestDependencies(project)

  sourceSets {
    // commonMain compiles for linuxX64 too: JsonFormat and every serializer without platform code.
    commonMain {
      dependencies {
        api(project(Projects.open.annotations))
        api(project(Projects.open.units.unit))

        api(libs.kotlinx.serialization.core)
        api(libs.kotlinx.serialization.json)
      }
    }

    // The serializers built on kotlin-lang, kotlin-collections, kotlin-bytearray and i18n, and the expect serializers without a linuxX64 actual.
    val jvmAndWebMain by creating {
      dependsOn(commonMain.get())
      dependencies {
        api(project(Projects.open.commons.kotlinLang))
        api(project(Projects.open.commons.kotlinCollections)) //required to compile the serializers
        api(project(Projects.open.commons.kotlinBytearray)) //required to compile the serializers
        api(project(Projects.open.commons.i18n)) //required for DoubleAsIsoDateTimeSerializer
      }
    }

    webMain {
      dependsOn(jvmAndWebMain)
    }

    jvmMain {
      dependsOn(jvmAndWebMain)
      dependencies {
        api(project(Projects.open.commons.concurrent))
        api(libs.kotlin.reflect) //for plausibility checks
        api(libs.bson.kotlinx)
      }
    }

    jvmTest {
      dependencies {
        implementation(project(Projects.open.commons.testUtils))
        implementation(project(Projects.open.commons.kotlinxSerializationTestUtils))
        implementation(project(Projects.open.commons.uuid))
        implementation(project(Projects.open.commons.version)) //to compare the bson-kotlinx version numerically
      }
    }
  }
}
