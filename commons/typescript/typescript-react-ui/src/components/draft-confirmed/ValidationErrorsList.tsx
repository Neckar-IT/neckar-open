import { cn } from "cn";
import { LinkIcon } from "lucide-react";
import { Link } from "react-router";
import type { FieldValidationError } from "./validation";

interface ValidationErrorsListProps {
  errors: FieldValidationError[];
  className?: string;
  "data-slot"?: string;
}

/**
 * Renders a list of validation errors with optional links.
 */
export function ValidationErrorsList({
  errors,
  className,
  "data-slot": dataSlot = "validation-errors-list",
}: ValidationErrorsListProps): React.ReactElement {
  return (
    <ul data-slot={dataSlot} className={cn("mt-1 pl-6", className)}>
      {errors.map((validationError, index) => (
        <li key={index} className="list-disc text-sm">
          <span>{validationError.message}</span>
          {validationError.linkTo ? (
            <Link to={validationError.linkTo} className="text-primary">
              <LinkIcon className="ml-1.5 inline size-4" />
            </Link>
          ) : null}
        </li>
      ))}
    </ul>
  );
}
