/**
 * Imports
 */

import { cn } from "cn";
import type { ReactNode } from "react";
import { RemoveButton } from "../../actions/remove-button";
import { Badge, type BadgeProps } from "../../primitives/badge";

/**
 * Prop Types
 */

type RemovableBadgeProps = Omit<BadgeProps, "children" | "asChild"> & {
  children: ReactNode;
  /** The accessible name of the ×, naming the entry, such as `Remove label ci`. */
  removeLabel: string;
  /** Removes the entry; without it the badge shows no ×, such as while the list cannot change. */
  onRemove?: () => void;
  disabled?: boolean;
};

/**
 * Badge of one entry in a list, such as a tag, with a × that removes it; the text truncates, the × stays.
 */

export function RemovableBadge({
  children,
  removeLabel,
  onRemove,
  disabled,
  variant = "secondary",
  className,
  ...rest
}: RemovableBadgeProps): React.ReactElement {
  return (
    <Badge
      data-slot="removable-badge"
      data-keep-width
      className={cn("h-auto max-w-full min-w-0 gap-1 rounded pr-0.5", className)}
      variant={variant}
      {...rest}
    >
      <span className="flex min-w-0 items-center gap-1 truncate">{children}</span>
      {onRemove === undefined ? null : <RemoveButton disabled={disabled} label={removeLabel} onRemove={onRemove} />}
    </Badge>
  );
}
