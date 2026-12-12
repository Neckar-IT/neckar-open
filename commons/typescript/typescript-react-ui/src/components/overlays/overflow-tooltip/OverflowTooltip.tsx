/**
 * Imports
 */

import { cn } from "cn";
import { type ReactNode, useRef, useState } from "react";
import { Tooltip, TooltipContent, TooltipTrigger } from "../../primitives/tooltip";

/**
 * Prop Types
 */

interface OverflowTooltipProps {
  /** The full text, shown in the tooltip. */
  content: ReactNode;
  /** The line whose text may be cut; the wrapper is a block that shrinks in a flex row. */
  children: ReactNode;
  side?: "top" | "right" | "bottom" | "left";
  /** The content shows more than the line, such as a note: the tooltip opens while the line fits as well. */
  showsMore?: boolean;
  /** Milliseconds the pointer rests on the line before the tooltip opens. */
  delayDuration?: number;
  className?: string;
}

/**
 * Tooltip with the full text of a line that truncates: it opens only while the line or an element in it is cut, so a list of
 * short lines stays quiet; `showsMore` opens it for a fitting line too. The content wraps to several lines up to a readable width.
 */

export function OverflowTooltip({
  content,
  children,
  showsMore = false,
  side = "right",
  delayDuration = 400,
  className,
}: OverflowTooltipProps): React.ReactElement {
  const lineRef = useRef<HTMLSpanElement>(null);
  const [open, setOpen] = useState(false);
  return (
    <Tooltip delayDuration={delayDuration} onOpenChange={(next) => setOpen(next && (showsMore || isCut(lineRef.current)))} open={open}>
      <TooltipTrigger asChild>
        <span className={cn("block min-w-0", className)} data-slot="overflow-tooltip" ref={lineRef}>
          {children}
        </span>
      </TooltipTrigger>
      <TooltipContent className="max-w-sm leading-snug whitespace-normal" side={side} sideOffset={6}>
        {content}
      </TooltipContent>
    </Tooltip>
  );
}

/** Whether [line] or one of its elements shows less than its content in width. */
function isCut(line: HTMLElement | null): boolean {
  if (line === null) {
    return false;
  }
  return [line, ...line.querySelectorAll<HTMLElement>("*")].some((element) => element.scrollWidth > element.clientWidth);
}
