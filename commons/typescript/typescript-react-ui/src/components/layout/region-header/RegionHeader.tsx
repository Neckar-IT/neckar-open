/**
 * Imports
 */

import { cn } from "cn";
import type { CSSProperties, ReactNode } from "react";

/**
 * Prop Types
 */

interface RegionHeaderProps {
  /** The content of the heading. */
  title: ReactNode;
  /** What stands beside the title, such as a path. */
  addition?: ReactNode;
  /** The second line, such as counts. */
  figures?: ReactNode;
  /** The controls at the end of the title line. */
  actions?: ReactNode;
  className?: string;
  style?: CSSProperties;
}

/**
 * Header of a region of a board, such as a column: one line with the title, its addition and the actions, one line of muted
 * mono figures below. Equal heights and paddings put the titles of regions side by side on one baseline.
 */

export function RegionHeader({ title, addition, figures, actions, className, style }: RegionHeaderProps): React.ReactElement {
  return (
    <header className={cn("flex shrink-0 flex-col gap-0.5 px-3 pt-2.5 pb-2", className)} data-slot="region-header" style={style}>
      <div className="flex h-6 min-w-0 items-center gap-2">
        <h2 className="text-foreground min-w-0 shrink truncate text-[15px] leading-6 font-semibold">{title}</h2>
        {addition}
        <div className="ml-auto flex shrink-0 items-center gap-1.5">{actions}</div>
      </div>
      <div className="text-muted-foreground flex h-4 min-w-0 items-center gap-x-2 overflow-hidden font-mono text-[11px] whitespace-nowrap">
        {figures}
      </div>
    </header>
  );
}
