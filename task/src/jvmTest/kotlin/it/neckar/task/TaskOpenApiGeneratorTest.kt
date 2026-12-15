/*
 * Copyright (C) 2013-2026 Neckar IT GmbH, Mössingen, Germany
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Linking this library statically or dynamically with other modules is
 * making a combined work based on this library. Thus, the terms and
 * conditions of the GNU General Public License cover the whole combination.
 *
 * As a special exception, the copyright holders of this library give you
 * permission to link this library with independent modules, regardless of
 * the license terms of these independent modules, and to copy and distribute
 * the resulting combined work under terms of your choice, provided that every
 * copy of the combined work is accompanied by a complete copy of the source
 * code of this library.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package it.neckar.task

import it.neckar.open.kotlin.serializers.toStringPretty
import it.neckar.open.test.utils.LocalResourceGenerationSupport
import it.neckar.rest.openapi.OpenApiJsonGenerator
import it.neckar.rest.openapi.OpenApiMetaData
import it.neckar.rest.openapi.documentation.DocumentationProvider
import it.neckar.rest.openapi.schema.SchemaDescriptor
import it.neckar.task.rest.messages.AssignTaskRequest
import it.neckar.task.rest.messages.CompleteTaskRequest
import it.neckar.task.rest.messages.NewTaskRequest
import it.neckar.task.rest.messages.StartTaskRequest
import it.neckar.task.rest.messages.UpsertTaskRequest
import it.neckar.task.rest.views.NewTaskTemplate
import it.neckar.task.rest.views.TaskActionView
import it.neckar.task.rest.views.TaskAssignmentView
import it.neckar.task.rest.views.TaskTableEntry
import it.neckar.task.rest.views.TaskUserView
import it.neckar.task.rest.views.TaskView
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Generates `openapi-task.json`, the views and requests of a task that the components of
 * `@neckar-hub/typescript-react-ui/task` read. The routes live in each product, so the types are listed as `additionalTypes`.
 */
class TaskOpenApiGeneratorTest {
  @Test
  fun testGenerate() {
    val generator = OpenApiJsonGenerator(documentationProvider = DocumentationProvider.usingHarvestedSpecs())

    val generated = generator.generate(
      routes = emptyList(),
      additionalTypes = listOf(
        SchemaDescriptor.of<TaskStatus>(),
        SchemaDescriptor.of<TaskReference>(),
        SchemaDescriptor.of<TaskTableEntry>(),
        SchemaDescriptor.of<TaskView>(),
        SchemaDescriptor.of<TaskActionView>(),
        SchemaDescriptor.of<TaskAssignmentView>(),
        SchemaDescriptor.of<TaskUserView>(),
        SchemaDescriptor.of<NewTaskTemplate>(),
        SchemaDescriptor.of<NewTaskRequest>(),
        SchemaDescriptor.of<UpsertTaskRequest>(),
        SchemaDescriptor.of<AssignTaskRequest>(),
        SchemaDescriptor.of<StartTaskRequest>(),
        SchemaDescriptor.of<CompleteTaskRequest>(),
      ),
      metaData = OpenApiMetaData("Application Errors", "Contains application errors that might be provided with 4xx and 5xx status codes")
    )

    LocalResourceGenerationSupport(
      target = File("build/generated/openapi/main/openapi-task.json"),
    ).generate(generated.toStringPretty())
  }
}
