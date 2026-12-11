import { isKotlinBlank, trimAsKotlin } from "@neckar-hub/typescript-utils/lang";
import { z } from "zod";

/** `TaskTitle.MaxLength` of `:internal:open:task`, measured on the trimmed title; the corpus `TaskTitle.cases.json` holds both sides to it. */
const taskTitleMaxLength = 200;

/** The validation of the form "Neue Aufgabe"; the page that opens the form sets the references. */
export const taskCreateRequestSchema = z.object({
  // The form sends the title untrimmed; the server trims it before `TaskTitle` checks it.
  title: z.string().superRefine((title, ctx) => {
    // `too_small` with minimum 1 is the issue the zod error map of the i18n provider translates as a required field.
    if (isKotlinBlank(title)) ctx.addIssue({ code: "too_small", origin: "string", minimum: 1, inclusive: true, input: title });
    if (trimAsKotlin(title).length > taskTitleMaxLength) {
      ctx.addIssue({ code: "too_big", origin: "string", maximum: taskTitleMaxLength, inclusive: true, input: title });
    }
  }),
  description: z.string().nullish(),
  dueDate: z.iso.date().nullish(),
  assignee: z.string().nullish(),
});

export type TaskCreateRequestSchema = z.infer<typeof taskCreateRequestSchema>;

/** The empty form "Neue Aufgabe"; its blank title keeps an untouched form from being sent. */
export const taskCreateDefaultValues: z.input<typeof taskCreateRequestSchema> = {
  title: "",
  description: null,
  dueDate: null,
  assignee: null,
};
