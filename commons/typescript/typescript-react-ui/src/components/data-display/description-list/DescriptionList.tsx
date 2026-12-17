import { cn } from "cn";
import { createContext, useContext } from "react";
import { OrNoValue } from "../../text/no-value";

/** `comfortable` for a details page; `compact` for a side panel: less space between the rows, values in normal weight. */
export type DescriptionListDensity = "comfortable" | "compact";

const DensityContext = createContext<DescriptionListDensity>("comfortable");

/**
 * Definition list (`<dl>`) for label/value pairs.
 */
export function DescriptionList({
  className,
  children,
  density = "comfortable",
  ...rest
}: React.ComponentProps<"dl"> & { density?: DescriptionListDensity }): React.ReactElement {
  return (
    <DensityContext value={density}>
      <dl data-slot="description-list" className={cn("@container", className)} {...rest}>
        <div className="grid grid-cols-1 @3xl:grid-cols-[max-content_1fr]">{children}</div>
      </dl>
    </DensityContext>
  );
}

export function DescriptionListRow({ className, ...rest }: React.ComponentProps<"div">): React.ReactElement {
  const density = useContext(DensityContext);
  return (
    <div
      data-slot="description-list-row"
      className={cn(
        "border-border/40 border-b first:pt-0 last:border-b-0 last:pb-0 @3xl:col-span-2 @3xl:grid @3xl:grid-cols-subgrid @3xl:items-baseline @3xl:gap-x-8",
        density === "compact" ? "py-2" : "py-3",
        className,
      )}
      {...rest}
    />
  );
}

/** The label of a row; [action] stands at its end, such as the `AddEntryButton` of a list value. */
export function DescriptionListLabel({
  className,
  action,
  children,
  ...rest
}: React.ComponentProps<"dt"> & { action?: React.ReactNode }): React.ReactElement {
  return (
    <dt
      data-slot="description-list-label"
      className={cn(
        "text-muted-foreground mb-1 text-xs tracking-tight uppercase @3xl:mb-0",
        { "flex items-center justify-between": action !== undefined },
        className,
      )}
      {...rest}
    >
      {children}
      {action}
    </dt>
  );
}

export function DescriptionListValue({
  className,
  fallback,
  children,
  ...rest
}: React.ComponentProps<"dd"> & { fallback?: React.ReactNode }): React.ReactElement {
  const density = useContext(DensityContext);
  return (
    <dd
      data-slot="description-list-value"
      className={cn("text-sm", density === "compact" ? "font-normal" : "font-medium", className)}
      {...rest}
    >
      <OrNoValue fallback={fallback}>{children}</OrNoValue>
    </dd>
  );
}

/**
 * One row of label and value; [action] stands at the end of the label. A row that needs its own classes on a part
 * composes `DescriptionListRow`, `DescriptionListLabel` and `DescriptionListValue` instead.
 */
export function DescriptionListItem({
  label,
  action,
  fallback,
  className,
  children,
  "data-slot": dataSlot = "description-list-item",
}: {
  label: React.ReactNode;
  action?: React.ReactNode;
  fallback?: React.ReactNode;
  className?: string;
  children?: React.ReactNode;
  "data-slot"?: string;
}): React.ReactElement {
  return (
    <DescriptionListRow data-slot={dataSlot} className={className}>
      <DescriptionListLabel action={action}>{label}</DescriptionListLabel>
      <DescriptionListValue fallback={fallback}>{children}</DescriptionListValue>
    </DescriptionListRow>
  );
}

/**
 * The several values of one [DescriptionListValue], one per line.
 *
 * A row that holds a list — the contact persons of a publisher, the inverter manufacturers a device
 * is compatible with — puts each entry on its own line rather than running them together in one.
 * Render nothing for an empty list, so [DescriptionListValue] shows its no-value fallback.
 */
export function DescriptionListValueStack({ className, ...rest }: React.ComponentProps<"div">): React.ReactElement {
  return <div data-slot="description-list-value-stack" className={cn("flex flex-col gap-1", className)} {...rest} />;
}
