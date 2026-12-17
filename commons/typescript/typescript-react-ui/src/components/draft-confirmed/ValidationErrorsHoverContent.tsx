import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import type { FieldValidationError } from "./validation";
import { ValidationErrorsList } from "./ValidationErrorsList";

interface ValidationErrorsHoverContentProps {
  errors: FieldValidationError[];
  className?: string;
  "data-slot"?: string;
}

/**
 * Content for a HoverCard that explains why an entity cannot be confirmed.
 * Shows a heading and a list of validation errors.
 */
export function ValidationErrorsHoverContent({
  errors,
  className,
  "data-slot": dataSlot = "validation-errors-hover-content",
}: ValidationErrorsHoverContentProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();

  return (
    <div data-slot={dataSlot} className={className}>
      <p className="font-semibold">{t("validation.preventConfirmation")}</p>
      <ValidationErrorsList errors={errors} />
    </div>
  );
}
