import it.neckar.projects.project


import it.neckar.projects.Projects

import it.neckar.gradle.addKotlinTestDependencies

import it.neckar.gradle.addAnnotationDependencies

description = """IO"""


plugins {
  `java-library`
  kotlinJvm
}

dependencies {
  addAnnotationDependencies(project)

  implementation(project(Projects.open.commons.kotlinLang))
  implementation(libs.commons.io)

  addKotlinTestDependencies(project)
}
