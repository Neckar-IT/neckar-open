/**
 * Imports
 */

import { cn } from "cn";
import { type ReactNode, useLayoutEffect, useRef, useState } from "react";

/**
 * Scrolling list of [count] rows of [rowHeight] pixels that mounts only the rows in view, for lists of thousands of rows. Spacers above and below keep the
 * scroll height of the whole list.
 */
export function VirtualList({
  count,
  rowHeight,
  overscan = 4,
  label,
  className,
  renderRow,
  reveal,
  "data-slot": dataSlot = "virtual-list",
}: {
  count: number;
  /** The height of every row in pixels. */
  rowHeight: number;
  /** The rows mounted above and below the view, so a quick scroll shows no gap. */
  overscan?: number;
  label: string;
  className?: string;
  "data-slot"?: string;
  renderRow: (position: number) => ReactNode;
  /** The row to scroll into view whenever its key changes, such as the selected objective after its path opened. */
  reveal: { readonly key: string; readonly position: number } | null;
}): React.ReactElement {
  const ref = useRef<HTMLUListElement>(null);
  const [scrollTop, setScrollTop] = useState(0);
  const revealKey = reveal?.key ?? null;
  const revealPosition = reveal?.position ?? -1;
  // Runs per selected key only, so the actor's own scrolling stays where it is while the tree changes around it.
  useLayoutEffect(() => {
    const element = ref.current;
    if (element === null || revealKey === null || revealPosition < 0) {
      return;
    }
    const top = revealPosition * rowHeight;
    const bottom = top + rowHeight;
    const view = element.clientHeight;
    if (top < element.scrollTop) {
      element.scrollTop = Math.max(0, top - rowHeight);
    } else if (bottom > element.scrollTop + view) {
      element.scrollTop = bottom - view + rowHeight;
    } else {
      return;
    }
    setScrollTop(element.scrollTop);
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- the position follows the key; a new position alone is no reveal
  }, [revealKey, rowHeight]);
  // Without a measurement, as in a test, the list shows the rows of a tall viewport.
  const [height, setHeight] = useState(1200);
  useLayoutEffect(() => {
    const element = ref.current;
    if (element === null || typeof ResizeObserver === "undefined") {
      return;
    }
    const observer = new ResizeObserver(([entry]) => {
      const measured = entry?.contentRect.height ?? 0;
      if (measured > 0) {
        setHeight(measured);
      }
    });
    observer.observe(element);
    return () => observer.disconnect();
  }, []);
  const first = Math.max(0, Math.floor(scrollTop / rowHeight) - overscan);
  const last = Math.min(count, Math.ceil((scrollTop + height) / rowHeight) + overscan);
  const positions = Array.from({ length: last - first }, (_, offset) => first + offset);
  return (
    <ul
      data-slot={dataSlot}
      aria-label={label}
      className={cn("overflow-y-auto", className)}
      onScroll={(event) => setScrollTop(event.currentTarget.scrollTop)}
      ref={ref}
    >
      <li aria-hidden="true" style={{ height: first * rowHeight }} />
      {positions.map(renderRow)}
      <li aria-hidden="true" style={{ height: (count - last) * rowHeight }} />
    </ul>
  );
}
