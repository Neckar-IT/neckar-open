import type { FieldValidationError } from "../../draft-confirmed/validation";
import { toast } from "../../feedback";

/** Shows one error toast per text, for a validation failure whose fields no open form owns. */
export function toastValidationErrors(texts: readonly FieldValidationError[]): void {
  for (const { message } of texts) {
    toast.error(message);
  }
}
