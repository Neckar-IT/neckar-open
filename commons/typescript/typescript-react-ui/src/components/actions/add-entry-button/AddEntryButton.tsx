/**
 * Imports
 */

import { cn } from "cn";
import { PlusIcon } from "lucide-react";
import { Button } from "../../primitives/button";

/**
 * Prop Types
 */

interface AddEntryButtonProps {
  /** The accessible name and tooltip, naming the list, such as `Add a label`. */
  label: string;
  onAdd: () => void;
  disabled?: boolean;
  className?: string;
  "data-slot"?: string;
}

/**
 * Small ghost + beside the heading of a list that opens the input for a new entry, the counterpart of `RemoveButton`.
 */

export function AddEntryButton({
  label,
  onAdd,
  disabled,
  className,
  "data-slot": dataSlot = "add-entry-button",
}: AddEntryButtonProps): React.ReactElement {
  return (
    <Button
      data-slot={dataSlot}
      aria-label={label}
      className={cn("text-muted-foreground size-5 shrink-0", className)}
      disabled={disabled}
      onClick={onAdd}
      size="icon-xs"
      title={label}
      type="button"
      variant="ghost"
    >
      <PlusIcon />
    </Button>
  );
}
