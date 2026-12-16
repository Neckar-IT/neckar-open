import type { FieldValues, Path, UseFormReturn } from "react-hook-form";
import type { ValidationErrorText } from "../../draft-confirmed/validation";

/**
 * Marks each field the form owns with its first text; every other text, a later text of a marked field included, goes to `root`,
 * one per line. Without such a text, `root` stays untouched.
 */
export function setServerValidationErrors<Values extends FieldValues, Field extends string>(
  form: UseFormReturn<Values>,
  texts: readonly ValidationErrorText<Field>[],
  formFields: Partial<Record<Field, Path<Values>>>,
): void {
  const markedPaths = new Set<Path<Values>>();
  const rootMessages: string[] = [];

  for (const { field, message } of texts) {
    const path = field === null ? undefined : formFields[field];
    if (path === undefined || markedPaths.has(path)) {
      rootMessages.push(message);
    } else {
      markedPaths.add(path);
      form.setError(path, { type: "server", message });
    }
  }

  if (rootMessages.length > 0) {
    form.setError("root", { type: "server", message: rootMessages.join("\n") });
  }
}
