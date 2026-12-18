import { cn } from "cn";
import type { ReactNode } from "react";

type TwoLineCellProps = Omit<React.ComponentProps<"div">, "children"> & {
  primary: ReactNode;
  /** `null`, `undefined` and `false` render no second line. */
  secondary?: ReactNode;
  "data-slot"?: string;
};

/**
 * Table cell content with an emphasised first line and a muted second line; both lines fit into the `h-14` of `TableCell`.
 */
export function TwoLineCell({
  primary,
  secondary,
  className,
  "data-slot": dataSlot = "two-line-cell",
  ...props
}: TwoLineCellProps): React.ReactElement {
  const hasSecondary = secondary !== null && secondary !== undefined && secondary !== false;
  return (
    <div data-slot={dataSlot} className={cn("flex min-w-0 flex-col justify-center", className)} {...props}>
      <TwoLineCellPrimary>{primary}</TwoLineCellPrimary>
      {hasSecondary ? <TwoLineCellSecondary>{secondary}</TwoLineCellSecondary> : null}
    </div>
  );
}

interface TwoLineCellLineProps {
  children?: ReactNode;
  className?: string;
  "data-slot"?: string;
}

/** First line of `TwoLineCell`, for an own two-line layout of an app. */
export function TwoLineCellPrimary({
  children,
  className,
  "data-slot": dataSlot = "two-line-cell-primary",
}: TwoLineCellLineProps): React.ReactElement {
  return (
    <div data-slot={dataSlot} className={cn("truncate font-medium", className)}>
      {children}
    </div>
  );
}

/** Second line of `TwoLineCell`, for an own two-line layout of an app; `font-normal` keeps it lighter than a bold card header around it. */
export function TwoLineCellSecondary({
  children,
  className,
  "data-slot": dataSlot = "two-line-cell-secondary",
}: TwoLineCellLineProps): React.ReactElement {
  return (
    <div data-slot={dataSlot} className={cn("text-muted-foreground truncate text-xs font-normal", className)}>
      {children}
    </div>
  );
}
