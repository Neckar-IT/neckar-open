/**
 * Imports
 */

import { cn } from "cn";
import { ChevronRightIcon } from "lucide-react";
import { UnstyledButton } from "../../primitives/unstyled-button";

/**
 * Prop Types
 */

interface ExpandToggleProps {
  expanded: boolean;
  /** The accessible name, naming the row, such as `Expand: PLATFORM`. */
  label: string;
  onToggle: () => void;
  className?: string;
}

/**
 * Chevron that opens and closes the children of a tree row. The hit area spans the full height of the row and 20px in
 * width, its negative margin keeps the 12px footprint of the chevron in the row layout.
 */

export function ExpandToggle({ expanded, label, onToggle, className }: ExpandToggleProps): React.ReactElement {
  return (
    <UnstyledButton
      aria-expanded={expanded}
      aria-label={label}
      className={cn(
        "text-muted-foreground hover:text-foreground -mx-1 flex w-5 shrink-0 items-center justify-center self-stretch rounded-sm",
        className,
      )}
      data-slot="expand-toggle"
      onClick={onToggle}
    >
      <ChevronRightIcon className={cn("size-3 transition-transform", expanded && "rotate-90")} />
    </UnstyledButton>
  );
}
