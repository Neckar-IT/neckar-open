import com.diffplug.gradle.spotless.SpotlessExtension
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import it.neckar.gradle.BuildplatformPlugins
import it.neckar.gradle.ansiConsole
import it.neckar.gradle.mergeRequestGate
import it.neckar.gradle.publishing.MavenCentralPublicationRules
import it.neckar.gradle.publishing.MavenCentralPublishingPlugin
import it.neckar.projects.Projects
import it.neckar.projects.isPublishedModule

val openProjectDirectory: File = projectDir

/** The public read-only mirror of every file git tracks under internal/open; `main` holds the newest release. */
val openMirrorUrl: String = "https://github.com/Neckar-IT/neckar-open"

/** MeisterCharts is licensed under Apache 2.0, every other module under GPLv3 with Classpath Exception: file headers and POMs alike. */
fun Project.isApacheLicensed(): Boolean = projectDir.startsWith(openProjectDirectory.resolve("meistercharts"))

allprojects {

  // The publish boundary is the directory, not a per-module opt-in: everything below this project
  // is exported and depends on nothing outside internal/open. Applied here rather than by each build
  // script, so a new module is fenced the moment it exists.
  apply(plugin = BuildplatformPlugins.OpenModule)

  // Skip meistercharts — has its own Spotless configuration
  if (isApacheLicensed().not()) {
    apply(plugin = "com.diffplug.spotless")

    extensions.configure<SpotlessExtension> {
      isEnforceCheck = false // Don't fail build on formatting violations — nightly housekeeping fixes them automatically
      kotlin {
        target("src/**/*.kt")
        targetExclude("src/**/ksp/sample/**/*.kt")
        licenseHeaderFile(openProjectDirectory.resolve("config/license-headers/gplv3-with-classpath-exception.template"))
      }
    }
  }
}

// verifyMavenCentralPublishing for the published modules below; the plugin makes every publish task sign, snapshots included.
apply(plugin = BuildplatformPlugins.MavenCentralPublishing)

// Every publish task writes its coordinates into a file of its own here, which publishingSummary prints; the files keep the
// configuration cache free of state shared between tasks.
val publishingSummaryDirectory: File = layout.buildDirectory.dir("publishing-summary").get().asFile
val clearPublishingSummary: TaskProvider<Delete> = tasks.register<Delete>("clearPublishingSummary") {
  description = "Deletes the coordinates an earlier build staged or installed, so publishingSummary names those of this build alone"
  delete(publishingSummaryDirectory)
}

subprojects {
  if (Projects.open.isPublishedModule(this).not()) {
    return@subprojects
  }

  val project = this
  val mirrorPath: String = projectDir.relativeTo(openProjectDirectory).invariantSeparatorsPath

  apply(plugin = "com.vanniktech.maven.publish")

  // The published modules are Kotlin — their javadoc JARs contain nothing but a manifest and only
  // exist because Maven Central requires the artifact. Modules without any Java source skip the task
  // as NO-SOURCE; a module whose only Java source is a package-private interop helper (meistercharts-fx:
  // GraphicsContextInterop) instead runs javadoc and fails with "No public or protected classes found
  // to document". Same empty JAR either way — do not fail the release over it.
  tasks.withType<Javadoc>().configureEach {
    isFailOnError = false
  }

  // Track staged artifacts for the final summary
  val summaryDirectory: File = publishingSummaryDirectory
  tasks.withType<PublishToMavenRepository>().configureEach {
    dependsOn(clearPublishingSummary)
    val console = ansiConsole
    val summaryFile: File = summaryDirectory.resolve(path.removePrefix(":").replace(':', '_'))
    // Read when the configuration cache stores the task, which discards the publication and the repository.
    val coordinates: Provider<String> = project.provider { "${publication.groupId}:${publication.artifactId}:${publication.version}" }
    val stagesNothing: Provider<Boolean> = project.provider { repository.name == MavenCentralPublishingPlugin.RepositoryName }
    doLast {
      // verifyMavenCentralPublishing stages nothing.
      if (stagesNothing.get()) return@doLast
      val coords = coordinates.get()
      summaryFile.parentFile.mkdirs()
      summaryFile.writeText(coords)
      logger.lifecycle("  📦 Staged ${console.green(coords)}")
    }
  }
  tasks.withType<PublishToMavenLocal>().configureEach {
    dependsOn(clearPublishingSummary)
    val console = ansiConsole
    val summaryFile: File = summaryDirectory.resolve(path.removePrefix(":").replace(':', '_'))
    // Read when the configuration cache stores the task, which discards the publication.
    val coordinates: Provider<String> = project.provider { "${publication.groupId}:${publication.artifactId}:${publication.version}" }
    doLast {
      val coords = coordinates.get()
      summaryFile.parentFile.mkdirs()
      summaryFile.writeText(coords)
      logger.lifecycle("  📦 Installed ${console.green(coords)} → ${console.cyan("Maven Local")}")
    }
  }

  // A publication that declares an artifact no task produces fails when its Gradle metadata is
  // generated - and that happens only when somebody publishes, which here is a manual release. Making
  // `build` generate the metadata moves the failure into every merge request pipeline. Measured free:
  // the artifacts are built by then anyway.
  tasks.named("build") {
    dependsOn(tasks.withType(GenerateModuleMetadata::class.java))
    dependsOn(tasks.withType(GenerateMavenPom::class.java))
  }

  // Maven Central rejects the whole deployment for one POM dependency without a version, which a dependency declared by
  // coordinates alone produces; the check runs with every build instead of first in the tag pipeline.
  tasks.withType<GenerateMavenPom>().configureEach {
    doLast {
      // Read at execution: the java publication of a JVM-only module sets the destination after this block.
      val pomFile = (this as GenerateMavenPom).destination
      val versionless: List<String> = MavenCentralPublicationRules.dependenciesWithoutVersion(pomFile)
      check(versionless.isEmpty()) { "$pomFile names dependencies without a version: ${versionless.joinToString()}" }
    }
  }

  extensions.configure<MavenPublishBaseExtension>("mavenPublishing") {
    publishToMavenCentral()
    signAllPublications()

    coordinates(project.group.toString(), project.name, project.version.toString())

    pom {
      name.set(project.name)
      // The description is maintained per module via `description = "..."` in its build.gradle.kts.
      // Read lazily so the module's own build script (which runs after this subprojects block) has
      // set it by pom-generation time, and fail the publish rather than shipping a placeholder when
      // it is missing. `checkPublishedModuleDescriptions` catches the same gap in CI before a publish.
      description.set(project.provider {
        project.description?.takeIf { it.isNotBlank() }
          ?: error(
            "Published module '${project.path}' has no POM description. " +
              "Add `description = \"...\"` (one or two English sentences describing what the library does) to its build.gradle.kts."
          )
      })
      url.set("$openMirrorUrl/tree/main/$mirrorPath")

      licenses {
        if (isApacheLicensed()) {
          license {
            name.set("Apache License 2.0")
            url.set("https://www.apache.org/licenses/LICENSE-2.0")
          }
        } else {
          license {
            name.set("GPLv3 with Classpath Exception")
            url.set("https://www.gnu.org/software/classpath/license.html")
          }
        }
      }
      developers {
        developer {
          id.set("jschneider")
          name.set("Johannes Schneider")
          email.set("js@neckar.it")
        }
      }

      scm {
        connection.set("scm:git:$openMirrorUrl.git")
        developerConnection.set("scm:git:$openMirrorUrl.git")
        url.set(openMirrorUrl)
      }
    }
  }
}

// Fails if any published module lacks a POM description. Part of `checkMergeRequest`, so a new module
// without a description is caught in CI before a publish, and mirrors the fail-on-missing that the
// pom `description` provider enforces at publish time.
val checkPublishedModuleDescriptions: TaskProvider<Task> = tasks.register("checkPublishedModuleDescriptions") {
  group = "verification"
  description = "Fails if any published internal/open module lacks a POM description"

  val modulesWithoutDescription: Provider<List<String>> = provider {
    subprojects
      .filter { Projects.open.isPublishedModule(it) }
      .filter { it.description.isNullOrBlank() }
      .map { it.path }
      .sorted()
  }

  doLast {
    val missing: List<String> = modulesWithoutDescription.get()

    if (missing.isNotEmpty()) {
      error(
        buildString {
          appendLine("The following published modules under internal/open have no POM description:")
          missing.forEach { appendLine("  $it") }
          appendLine()
          append("Add `description = \"...\"` (one or two English sentences describing what the library does) to each module's build.gradle.kts.")
        }
      )
    }
  }
}

mergeRequestGate(checkPublishedModuleDescriptions)

// Print a final summary after the build completes
val taskNames = gradle.startParameter.taskNames
// The tasks of MavenCentralPublishingPlugin upload nothing: no summary to print.
val isMavenCentral = taskNames.any {
  it.contains("MavenCentral", ignoreCase = true) && it.contains(MavenCentralPublishingPlugin.RepositoryName).not() && it.endsWith(MavenCentralPublishingPlugin.VerifyTaskName).not()
}
val isMavenLocal = taskNames.any { it.contains("MavenLocal", ignoreCase = true) }

if (isMavenCentral || isMavenLocal) {
  gradle.projectsEvaluated {
    val summaryDirectory: File = publishingSummaryDirectory
    val console = ansiConsole
    val installsToMavenLocal: Boolean = isMavenLocal
    val uploadsToMavenCentral: Boolean = isMavenCentral
    rootProject.tasks.register("publishingSummary") {
      description = "Prints a summary of all published artifacts"
      doLast {
        val publishedArtifacts: List<String> = summaryDirectory.listFiles().orEmpty().map { it.readText() }
        if (publishedArtifacts.isEmpty()) return@doLast

        val version = publishedArtifacts.first().substringAfterLast(':')
        val uniqueArtifacts = publishedArtifacts.distinct().sorted()
        val isSnapshot = version.endsWith("-SNAPSHOT")

        logger.lifecycle("")
        logger.lifecycle("════════════════════════════════════════════════════════════════")
        logger.lifecycle(console.green("  Publishing Summary"))
        logger.lifecycle("════════════════════════════════════════════════════════════════")
        logger.lifecycle("  Version:    ${console.orange(version)}")
        logger.lifecycle("  Artifacts:  ${console.orange("${uniqueArtifacts.size}")}")
        logger.lifecycle("")
        uniqueArtifacts.forEach { coords ->
          logger.lifecycle("    ${console.gray(coords)}")
        }
        logger.lifecycle("")

        if (installsToMavenLocal) {
          logger.lifecycle(console.green("  ✅ Installed to local Maven repository (~/.m2/repository/)"))
        }

        if (uploadsToMavenCentral) {
          if (isSnapshot) {
            logger.lifecycle(console.green("  ✅ Snapshots uploaded to Sonatype Snapshots"))
            logger.lifecycle("")
            logger.lifecycle("  Verify:")
            logger.lifecycle("    ${console.cyan("https://central.sonatype.com/repository/maven-snapshots/it/neckar/open/")}")
          } else {
            logger.lifecycle(console.green("  ✅ Staged on Central Portal (not yet released)"))
            logger.lifecycle("")
            logger.lifecycle("  Next steps:")
            logger.lifecycle("    1. Release the deployment once it is validated:")
            logger.lifecycle("       ${console.cyan("tools/bin/nit-maven-central poll --publish <deployment-id>")}")
            logger.lifecycle("       ${console.gray("(the deployment id stands in the 'deployment id:' line of the log above)")}")
            logger.lifecycle("       ${console.gray("The job 📦 Publish open to Maven Central of the tag pipeline runs this for a release tag open-$version.")}")
            logger.lifecycle("    2. Artifacts visible after ~10-30 min:")
            logger.lifecycle("       ${console.cyan("https://central.sonatype.com/search?q=it.neckar.open")}")
          }
        }

        logger.lifecycle("════════════════════════════════════════════════════════════════")
        logger.lifecycle("")
      }
    }

    // Make all publish tasks finalizedBy the summary task
    allprojects {
      tasks.configureEach {
        if (name == "publishToMavenCentral" || name == "publishToMavenLocal") {
          finalizedBy(rootProject.tasks.named("publishingSummary"))
        }
      }
    }
  }
}
