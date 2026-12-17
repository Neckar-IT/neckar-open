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
  /** The lines whose text may be cut, by `truncate` or `line-clamp`; the wrapper is a block that shrinks in a flex row. */
  children: ReactNode;
  side?: "top" | "right" | "bottom" | "left";
  /** The content shows more than the lines, such as a note: the tooltip opens while the lines fit as well. */
  showsMore?: boolean;
  /** Milliseconds the pointer rests on the lines before the tooltip opens. */
  delayDuration?: number;
  className?: string;
  "data-slot"?: string;
}

/**
 * Tooltip with the full text of lines that truncate: it opens only while one of them is cut or hides an element, such as a
 * key that a container query drops; a list of short lines stays quiet. `showsMore` opens it for fitting lines too.
 */

export function OverflowTooltip({
  content,
  children,
  showsMore = false,
  side = "right",
  delayDuration = 400,
  className,
  "data-slot": dataSlot = "overflow-tooltip",
}: OverflowTooltipProps): React.ReactElement {
  const lineRef = useRef<HTMLSpanElement>(null);
  const [open, setOpen] = useState(false);
  return (
    <Tooltip
      delayDuration={delayDuration}
      onOpenChange={(next) => setOpen(next && (showsMore || showsLessThanContent(lineRef.current)))}
      open={open}
    >
      <TooltipTrigger asChild>
        <span className={cn("block min-w-0", className)} data-slot={dataSlot} ref={lineRef}>
          {children}
        </span>
      </TooltipTrigger>
      <TooltipContent className="max-w-sm leading-snug whitespace-normal" side={side} sideOffset={6}>
        {content}
      </TooltipContent>
    </Tooltip>
  );
}

/** Whether [line] or one of its elements is cut or hidden. */
function showsLessThanContent(line: HTMLElement | null): boolean {
  if (line === null) {
    return false;
  }
  return [line, ...line.querySelectorAll<HTMLElement>("*")].some(
    (element) =>
      element.scrollWidth > element.clientWidth ||
      getComputedStyle(element).display === "none" ||
      (isClamped(element) && element.scrollHeight > element.clientHeight),
  );
}

/** Only under `line-clamp` a greater content height means cut text; the zero-height sizer of `MiddleTruncate` overflows uncut. */
function isClamped(element: HTMLElement): boolean {
  const clamp = getComputedStyle(element).getPropertyValue("-webkit-line-clamp");
  return clamp !== "" && clamp !== "none";
}
