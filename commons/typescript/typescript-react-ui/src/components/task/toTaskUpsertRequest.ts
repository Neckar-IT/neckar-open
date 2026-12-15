import type { UpsertTaskRequest } from "@neckar-hub/typescript-utils/openapi-types";
import type { TaskUpsertRequestSchema } from "./taskUpsertRequestSchema";

/** The `toRequest` of `useUpsertAction`: `baseVersion` is `null` for a new task and the loaded `currentVersion` for a stored one. */
export function toTaskUpsertRequest(values: TaskUpsertRequestSchema, baseVersion: number | null): UpsertTaskRequest {
  return {
    ...values,
    description: values.description ?? null,
    dueDate: values.dueDate ?? null,
    baseVersion,
  };
}
