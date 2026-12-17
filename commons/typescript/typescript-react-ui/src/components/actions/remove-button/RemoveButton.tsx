/**
 * Imports
 */

import { cn } from "cn";
import { XIcon } from "lucide-react";
import { Button } from "../../primitives/button";

/**
 * Prop Types
 */

interface RemoveButtonProps {
  /** The accessible name and tooltip, naming the entry, such as `Remove label ci`. */
  label: string;
  onRemove: () => void;
  disabled?: boolean;
  className?: string;
  "data-slot"?: string;
}

/**
 * Small ghost × that removes one entry of a list, such as a tag, a link or a reference; it turns destructive on hover.
 */

export function RemoveButton({
  label,
  onRemove,
  disabled,
  className,
  "data-slot": dataSlot = "remove-button",
}: RemoveButtonProps): React.ReactElement {
  return (
    <Button
      data-slot={dataSlot}
      aria-label={label}
      className={cn("text-muted-foreground hover:text-destructive size-4 shrink-0", className)}
      disabled={disabled}
      onClick={(event) => {
        event.stopPropagation();
        onRemove();
      }}
      size="icon-xs"
      title={label}
      type="button"
      variant="ghost"
    >
      <XIcon className="size-3" />
    </Button>
  );
}
