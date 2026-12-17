import { cn } from "cn";
import type { ReactElement, ReactNode } from "react";
import { Group, Panel, type PanelProps, Separator, useDefaultLayout } from "react-resizable-panels";

export type ResizableGroupProps = {
  /** Key of the stored sizes in `localStorage`; unique per group of the app. */
  id: string;
  /** `horizontal` places the panels side by side, `vertical` stacks them. */
  orientation: "horizontal" | "vertical";
  className?: string;
  "data-slot"?: string;
  children: ReactNode;
};

/**
 * Panels side by side or stacked with a draggable `ResizableHandle` between two of them; restores the sizes of the last visit
 * from `localStorage`.
 *
 * A double click on a handle restores the default size of its panels. A focused handle (`role="separator"`) resizes with the
 * arrow keys and jumps to the minimum or maximum with Home and End.
 */
export function ResizableGroup({
  id,
  orientation,
  className,
  "data-slot": dataSlot = "resizable-group",
  children,
}: ResizableGroupProps): ReactElement {
  const { defaultLayout, onLayoutChanged } = useDefaultLayout({ id, onlySaveAfterUserInteractions: true });
  return (
    <Group
      data-slot={dataSlot}
      className={cn("h-full w-full", className)}
      defaultLayout={defaultLayout}
      id={id}
      onLayoutChanged={onLayoutChanged}
      orientation={orientation}
    >
      {children}
    </Group>
  );
}

export type ResizablePanelProps = Pick<PanelProps, "className" | "defaultSize" | "maxSize" | "minSize" | "onResize"> & {
  /** Identifies the panel in the stored sizes; keep it stable across releases. */
  id: string;
  "data-slot"?: string;
  children: ReactNode;
};

/**
 * One panel of a `ResizableGroup`. A number in `defaultSize`, `minSize` or `maxSize` is pixels, a string without unit is percent.
 */
export function ResizablePanel({
  id,
  className,
  "data-slot": dataSlot = "resizable-panel",
  defaultSize,
  minSize,
  maxSize,
  onResize,
  children,
}: ResizablePanelProps): ReactElement {
  return (
    <Panel
      data-slot={dataSlot}
      className={className}
      defaultSize={defaultSize}
      id={id}
      maxSize={maxSize}
      minSize={minSize}
      onResize={onResize}
    >
      {children}
    </Panel>
  );
}

export type ResizableHandleProps = {
  /** The accessible name of the handle, e.g. "Resize the details panel". */
  label: string;
  className?: string;
  "data-slot"?: string;
};

/**
 * The draggable line between two `ResizablePanel`s: one pixel wide, with a wider hit area and an accent while hovered,
 * focused or dragged.
 */
export function ResizableHandle({ label, className, "data-slot": dataSlot = "resizable-handle" }: ResizableHandleProps): ReactElement {
  return (
    <Separator
      aria-label={label}
      data-slot={dataSlot}
      className={cn(
        "bg-border relative flex shrink-0 items-center justify-center outline-none",
        "aria-[orientation=horizontal]:h-px aria-[orientation=vertical]:w-px",
        "after:absolute after:inset-y-0 after:left-1/2 after:w-2 after:-translate-x-1/2",
        "aria-[orientation=horizontal]:after:inset-x-0 aria-[orientation=horizontal]:after:inset-y-auto aria-[orientation=horizontal]:after:top-1/2 aria-[orientation=horizontal]:after:h-2 aria-[orientation=horizontal]:after:w-full aria-[orientation=horizontal]:after:translate-x-0 aria-[orientation=horizontal]:after:-translate-y-1/2",
        "data-[separator=active]:bg-primary data-[separator=focus]:bg-primary data-[separator=hover]:bg-primary transition-colors",
        className,
      )}
    />
  );
}
