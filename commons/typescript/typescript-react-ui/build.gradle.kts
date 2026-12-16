import com.github.gradle.node.pnpm.task.PnpmTask
import it.neckar.gradle.pnpm.StorybookSlot
import it.neckar.projects.Projects
import it.neckar.projects.project
import it.neckar.projects.sharing.OpenSharedFiles
import it.neckar.projects.sharing.resolvedFiles

description = """ react component library """

storybook {
  slot = StorybookSlot(0)
}

// `storybook`, its `run` alias, `storybookBuild` and `integrationTest` come from the pnpm configuration —
// every package with the matching script gets them, with the worktree's Storybook port wired in.

tasks.register<PnpmTask>("generateComponentCatalog") {
  description = "Generates the committed component catalog (CATALOG.md) from the TypeScript source."
  group = "build"

  args.set(listOf("run", "catalog:generate"))

  inputs.dir("src")
  inputs.dir("scripts")
  inputs.file("package.json")
  outputs.file(layout.projectDirectory.file("CATALOG.md"))
}

// The Vitest of `task` reads the corpora of the Kotlin `TaskTitle`, `TaskReference` and `Task` rules it mirrors.
val taskCases by resolvedFiles(OpenSharedFiles.TaskCases)

dependencies {
  taskCases(project(Projects.open.task))
}

tasks.named("pnpmRunBuild") {
  inputs.files(taskCases).withPropertyName("taskCases").withPathSensitivity(PathSensitivity.NAME_ONLY)
}
