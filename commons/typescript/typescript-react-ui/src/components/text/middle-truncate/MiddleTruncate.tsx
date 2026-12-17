/**
 * Imports
 */

import { truncateMiddle } from "@neckar-hub/typescript-utils/converters";
import { type ComponentProps, useLayoutEffect, useRef, useState } from "react";
import { OverflowTooltip } from "../../overlays/overflow-tooltip";
import { VisuallyHidden } from "../../primitives/visually-hidden";

/**
 * Prop Types
 */

interface MiddleTruncateProps {
  text: string;
  className?: string;
  tooltipSide?: ComponentProps<typeof OverflowTooltip>["side"];
}

/**
 * One line of an identifier cut in the middle to the width of the line, `neckar-…agent.3` for `neckar-hub.agent.3`; a cut line
 * shows the full text in a tooltip. A line without width, hidden or not laid out, shows the full text.
 */
export function MiddleTruncate({ text, className, tooltipSide }: MiddleTruncateProps): React.ReactElement {
  const lineRef = useRef<HTMLSpanElement>(null);
  const [shown, setShown] = useState(text);

  useLayoutEffect(() => {
    const line = lineRef.current;
    if (line === null) {
      return;
    }
    const fit = (): void => setShown(truncateToLine(text, line));
    fit();
    const observer = new ResizeObserver(fit);
    observer.observe(line);
    return () => observer.disconnect();
  }, [text]);

  const cut = shown !== text;
  return (
    // The class names style the wrapper; padding or a border on the measured line would cut the text without an ellipsis.
    <OverflowTooltip className={className} content={text} data-slot="middle-truncate" showsMore={cut} side={tooltipSide}>
      <span className="block min-w-0 overflow-hidden whitespace-nowrap" ref={lineRef}>
        {/* A screen reader reads the full text of a cut line; ARIA prohibits an aria-label on the generic span. */}
        <span aria-hidden={cut || undefined} className="block">
          {shown}
        </span>
        {cut ? <VisuallyHidden>{text}</VisuallyHidden> : null}
        {/* The full text gives the line its natural width, so a wider flex row widens a cut line again; as generated content it
            stays out of the DOM text and of a search in the page. */}
        <span aria-hidden="true" className="invisible block h-0 after:content-[attr(data-full-text)]" data-full-text={text} />
      </span>
    </OverflowTooltip>
  );
}

/**
 * Canvas text metrics and layout widths of the same text differ by a fraction of a pixel; a text within it counts as fitting.
 */
const SubpixelTolerance = 0.5;

function truncateToLine(text: string, line: HTMLElement): string {
  const width = line.getBoundingClientRect().width;
  if (width === 0) {
    return text;
  }
  const context = document.createElement("canvas").getContext("2d");
  if (context === null) {
    throw new Error("MiddleTruncate measures text with a 2D canvas context, and this document provides none");
  }
  const style = getComputedStyle(line);
  context.font = `${style.fontStyle} ${style.fontWeight} ${style.fontSize} ${style.fontFamily}`;
  // "normal" is no valid canvas letter spacing; a fresh canvas keeps its 0px, which equals it.
  context.letterSpacing = style.letterSpacing;
  return truncateMiddle(text, (candidate) => context.measureText(candidate).width <= width + SubpixelTolerance);
}
