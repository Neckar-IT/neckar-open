import { cn } from "cn";

interface IdentifierTextProps {
  value: string;
  className?: string;
  "data-slot"?: string;
}

/**
 * A technical identifier (id, subject id, capability key) in small muted monospace, set apart from the readable values around it.
 */
export function IdentifierText({ value, className, "data-slot": dataSlot = "identifier-text" }: IdentifierTextProps): React.ReactElement {
  return (
    <span data-slot={dataSlot} className={cn("text-muted-foreground font-mono text-xs", className)}>
      {value}
    </span>
  );
}
