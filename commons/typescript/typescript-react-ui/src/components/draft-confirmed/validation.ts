/**
 * Interface for a validation error associated with a draft- confirmed entity
 *
 * @property message - The error message to display
 * @property linkTo - Optional URL to link to for more details about the error
 * @property rowIndex - Zero-based position of the row of a list field the message is about; absent when it is about the field as a whole
 */
export type FieldValidationError = { message: string; linkTo?: string; rowIndex?: number };

/** One translated validation error; `field` is null for a rule no single property owns. */
export interface ValidationErrorText<Field extends string> extends FieldValidationError {
  field: Field | null;
}

/**
 * Flattens a field-keyed validation error record into a flat error list.
 */
export function collectFieldErrors(fieldErrors: Partial<Record<string, FieldValidationError[]>>): FieldValidationError[] {
  return Object.values(fieldErrors)
    .filter((errors) => errors !== undefined)
    .flat();
}

/**
 * Groups translated validation errors by their field, in input order; a text with `field: null` is dropped.
 */
export function fieldErrorsOf<Field extends string>(
  texts: readonly ValidationErrorText<Field>[],
): Partial<Record<Field, FieldValidationError[]>> {
  const fieldErrors: Partial<Record<Field, FieldValidationError[]>> = {};
  for (const { field, ...error } of texts) {
    if (field !== null) {
      (fieldErrors[field] ??= []).push(error);
    }
  }
  return fieldErrors;
}
