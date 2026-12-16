import it.neckar.projects.Projects

description = """ unmodified shadcn/ui primitives, written by the shadcn CLI only """

// typescript-react-ui wraps and re-exports every shadcn primitive; apps import from there.
checkPnpmWorkspaceDependencies {
  exclusiveConsumer = Projects.open.commons.typescript.typescriptReactUi.path
}
