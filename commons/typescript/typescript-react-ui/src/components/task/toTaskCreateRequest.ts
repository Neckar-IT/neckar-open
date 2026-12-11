import type { CreateTaskRequest, TaskReference } from "@neckar-hub/typescript-utils/openapi-types";
import type { TaskCreateRequestSchema } from "./taskCreateRequestSchema";

/** The request of the form "Neue Aufgabe" with the references the page that opened it sets. */
export function toTaskCreateRequest(values: TaskCreateRequestSchema, references: TaskReference[]): CreateTaskRequest {
  return {
    title: values.title,
    description: values.description ?? null,
    dueDate: values.dueDate ?? null,
    assignee: values.assignee ?? null,
    references,
  };
}
