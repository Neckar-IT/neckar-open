import it.neckar.gradle.addKotlinTestDependencies

import it.neckar.gradle.addAnnotationDependencies

plugins {
}

description = """Detekt Rules"""


dependencies {
  addAnnotationDependencies(project)
  addKotlinTestDependencies(project)

  // Do NOT add kotlin-compiler-embeddable here: it conflicts with the PSI of the
  // Analysis API artifacts that Detekt 2.0 loads, causing NoSuchMethodError at runtime.
  api(libs.detekt.api)

  testImplementation(libs.detekt.test)
}

// This module cannot run detekt on itself: the custom neckar-rules ruleset lives here and is
// loaded as a detektPlugins dep by every other project — not by this one (would be a circular
// reference). Without the plugin on the classpath, detekt rejects the neckar-rules section in
// internal/buildplatform/config/detekt/detekt.yml. Disable the self-check instead; every consumer of the rule still
// runs detekt normally.
tasks.matching { it.name.startsWith("detekt") }.configureEach {
  enabled = false
}
