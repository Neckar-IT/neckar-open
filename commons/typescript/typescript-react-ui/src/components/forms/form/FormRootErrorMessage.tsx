import { isNotDefined } from "@neckar-hub/typescript-utils/lang";
import { cn } from "cn";
import { useFormContext } from "react-hook-form";
import { FormErrorText } from "./FormErrorText";

/**
 * The rejections under `formState.errors.root` that no form field shows, one per line, such as a server rule spanning several properties.
 * {@link FormCardFooter} renders it; a form without a card renders it once above its buttons.
 */
export function FormRootErrorMessage({ className }: { className?: string }): React.ReactElement | null {
  const { formState } = useFormContext();
  const message = formState.errors.root?.message;

  if (isNotDefined(message)) {
    return null;
  }

  return (
    <FormErrorText data-slot="form-root-error-message" className={cn("whitespace-pre-line", className)} role="alert">
      {message}
    </FormErrorText>
  );
}
