import it.neckar.projects.project

import it.neckar.projects.Projects

import it.neckar.gradle.addKotlinTestDependencies

import it.neckar.gradle.addAnnotationDependencies

plugins {
  kotlinxSerialization
}

description = "Data model for the specifications harvested by the spec-harvest KSP processor."

dependencies {
  addAnnotationDependencies(project)
  addKotlinTestDependencies(project)

  api(libs.kotlinx.serialization.core)

  implementation(libs.kotlinx.serialization.json)

  testImplementation(project(Projects.open.commons.kotlinxSerializers))
  testImplementation(libs.kotlinx.serialization.core)
}
