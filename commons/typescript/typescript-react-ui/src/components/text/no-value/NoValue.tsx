import { cn } from "cn";

interface NoValueProps {
  className?: string;
  "data-slot"?: string;
  /**
   * Optional label to display instead of default "-"
   */
  children?: React.ReactNode;
}

/**
 * Shows a label that represents an undefined value.
 *
 * Sets a native `title` attribute with the displayed text for tooltip on hover.
 */
export function NoValue({ className, children, "data-slot": dataSlot = "no-value" }: NoValueProps): React.ReactElement {
  const displayText = children ?? "-";
  const titleText = typeof displayText === "string" ? displayText : undefined;

  return (
    <span data-slot={dataSlot} className={cn("text-muted-foreground italic", className)} title={titleText}>
      {displayText}
    </span>
  );
}
