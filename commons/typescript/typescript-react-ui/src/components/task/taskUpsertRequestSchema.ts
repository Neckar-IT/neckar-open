import { isKotlinBlank, trimAsKotlin } from "@neckar-hub/typescript-utils/lang";
import type { TaskReference, TaskUpsertSource } from "@neckar-hub/typescript-utils/openapi-types";
import { z } from "zod";

/** `TaskTitle.MaxLength` of `:internal:open:task`, measured on the trimmed title; the corpus `TaskTitle.cases.json` holds both sides to it. */
const taskTitleMaxLength = 200;

/** The title sent untrimmed; the server trims it before `TaskTitle` checks it. */
const taskTitleSchema = z.string().superRefine((title, ctx) => {
  // `too_small` with minimum 1 is the issue the zod error map of the i18n provider translates as a required field.
  if (isKotlinBlank(title)) ctx.addIssue({ code: "too_small", origin: "string", minimum: 1, inclusive: true, input: title });
  if (trimAsKotlin(title).length > taskTitleMaxLength) {
    ctx.addIssue({ code: "too_big", origin: "string", maximum: taskTitleMaxLength, inclusive: true, input: title });
  }
});

/** The validation of the form of a new and of a stored task; the assignee changes through "Zuweisen", the references stay those of the creation. */
export const taskUpsertRequestSchema = z.object({
  id: z.string(),
  title: taskTitleSchema,
  description: z.string().nullish(),
  dueDate: z.iso.date().nullish(),
  references: z.array(z.custom<TaskReference>()),
});

export type TaskUpsertRequestSchema = z.infer<typeof taskUpsertRequestSchema>;

/** The form filled from a `NewTaskTemplate` or a `TaskView`; the empty title of a template keeps an untouched form from being sent. */
export function toTaskUpsertDefaults(source: TaskUpsertSource): z.input<typeof taskUpsertRequestSchema> {
  return {
    id: source.id,
    title: source.title ?? "",
    description: source.description,
    dueDate: source.dueDate,
    references: source.references,
  };
}
