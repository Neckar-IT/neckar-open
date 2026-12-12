import it.neckar.projects.Projects
import it.neckar.projects.project
import it.neckar.projects.sharing.BuildplatformSharedFiles
import it.neckar.projects.sharing.OpenSharedFiles
import it.neckar.projects.sharing.resolvedFiles

description = """ common typescript utilities """

// The Vitest of `src/payment-formats` reads the corpora of the Kotlin value classes it mirrors.
val paymentFormatCases by resolvedFiles(OpenSharedFiles.PaymentFormatCases)

// `openapi-merge.sh` joins these specs into the one Orval converts to `openapi-types`.
val openapiSpecs by resolvedFiles(BuildplatformSharedFiles.OpenapiSpec)

dependencies {
  paymentFormatCases(project(Projects.open.customer))
  paymentFormatCases(project(Projects.open.commons.payment))

  openapiSpecs(project(Projects.open.rest.model))
  openapiSpecs(project(Projects.open.authRestApi))
  openapiSpecs(project(Projects.open.businessDomain))
  openapiSpecs(project(Projects.open.customer))
  openapiSpecs(project(Projects.open.task))
}

// A fixed directory, so `pnpm run build` outside Gradle merges the specs of the last Gradle run.
val collectOpenapiSpecs by tasks.registering(Sync::class) {
  description = "Copies the OpenAPI specs of the configuration `openapiSpecs` into build/openapi-specs, which `openapi-merge.sh` joins"
  from(openapiSpecs)
  into(layout.buildDirectory.dir("openapi-specs"))
  duplicatesStrategy = DuplicatesStrategy.FAIL
}

tasks.named("pnpmRunBuild") {
  inputs.files(paymentFormatCases).withPropertyName("paymentFormatCases").withPathSensitivity(PathSensitivity.NAME_ONLY)
  inputs.files(collectOpenapiSpecs).withPropertyName("openapiSpecs").withPathSensitivity(PathSensitivity.RELATIVE)
  outputs.dir(layout.buildDirectory.dir("generated/open-api")).withPropertyName("orvalGeneratedTypes")
}
