/**
 * Imports
 */

import { cn } from "cn";
import type { ReactNode } from "react";

/**
 * Prop Types
 */

interface PanelHeadingProps {
  children: ReactNode;
  /** The controls at the end of the line, such as a pin or delete button. */
  actions?: ReactNode;
  className?: string;
}

/**
 * Title of a side panel, such as the item it shows, with its [actions] at the end of the first line; a long title wraps
 * beside them.
 */

export function PanelHeading({ children, actions, className }: PanelHeadingProps): React.ReactElement {
  return (
    <div className={cn("flex items-start justify-between gap-2", className)} data-slot="panel-heading">
      <h2 className="text-foreground min-w-0 text-base leading-snug font-semibold">{children}</h2>
      {actions === undefined ? null : <div className="flex shrink-0 items-center gap-1.5">{actions}</div>}
    </div>
  );
}
