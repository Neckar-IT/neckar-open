/**
 * Imports
 */

import { cn } from "cn";
import type { ReactNode } from "react";

/**
 * Prop Types
 */

interface SectionHeadingProps {
  /** The heading level in the outline of the page. */
  level: 2 | 3 | 4;
  children: ReactNode;
  /** A figure or control at the end of the heading line, such as a count or the + that adds a value. */
  aside?: ReactNode;
  className?: string;
}

/**
 * Small uppercase mono heading above the values of a section, with an optional [aside] at the end of its line.
 */

export function SectionHeading({ level, children, aside, className }: SectionHeadingProps): React.ReactElement {
  const Heading = level === 2 ? "h2" : level === 3 ? "h3" : "h4";
  return (
    <Heading
      className={cn(
        "text-muted-foreground flex items-center justify-between gap-2 font-mono text-[10.5px] font-normal tracking-wide uppercase",
        className,
      )}
      data-slot="section-heading"
    >
      <span>{children}</span>
      {aside}
    </Heading>
  );
}
