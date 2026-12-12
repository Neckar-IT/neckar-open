/**
 * Imports
 */

import { cn } from "cn";

/**
 * Prop Types
 */

interface ColorDotProps {
  /** Any CSS color, such as `#7b97f2` or `var(--live)`. */
  color: string;
  shape?: "circle" | "square";
  /** `xs` 6 px, `sm` 8 px, `md` 12 px. */
  size?: "xs" | "sm" | "md";
  /** Whether a ring pulses around the dot, such as for something running now. */
  pulsing?: boolean;
  className?: string;
}

const sizeClasses = { xs: "size-1.5", sm: "size-2", md: "size-3" } as const;

/**
 * Small decorative dot in a color, such as the color of a group or the mark of a running process; hidden from assistive
 * technology, so the text beside it names what it marks.
 */

export function ColorDot({ color, shape = "circle", size = "sm", pulsing = false, className }: ColorDotProps): React.ReactElement {
  const rounding = shape === "circle" ? "rounded-full" : "rounded-[2px]";
  return (
    <span aria-hidden="true" className={cn("relative inline-flex shrink-0", sizeClasses[size], className)} data-slot="color-dot">
      {pulsing ? (
        <span className={cn("absolute inline-flex size-full animate-ping opacity-60", rounding)} style={{ backgroundColor: color }} />
      ) : null}
      <span className={cn("relative inline-flex size-full", rounding)} style={{ backgroundColor: color }} />
    </span>
  );
}
