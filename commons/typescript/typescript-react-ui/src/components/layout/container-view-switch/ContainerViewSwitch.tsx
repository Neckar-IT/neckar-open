import { useIsDisplayed } from "@neckar-hub/typescript-react-utils/utility-hooks";
import { cn } from "cn";
import type { ReactElement } from "react";

/** The `data-slot` of the empty element on which the browser evaluates the container query of the breakpoint. */
export const CONTAINER_VIEW_SWITCH_PROBE_SLOT = "container-view-switch-probe";

// Whole class names, so Tailwind finds them in the source.
const PROBE_CLASS_NAMES = {
  "3xl": "hidden @3xl:block",
} as const;

/** The container width from which `ContainerViewSwitch` renders its wide view: `3xl` is 48rem. */
export type ContainerViewSwitchBreakpoint = keyof typeof PROBE_CLASS_NAMES;

export interface ContainerViewSwitchProps {
  className?: string;
  "data-slot"?: string;
  /** Defaults to `3xl`. */
  breakpoint?: ContainerViewSwitchBreakpoint;
  narrowView: ReactElement;
  wideView: ReactElement;
}

/**
 * Renders `wideView` in a container from `breakpoint` on, `narrowView` in a narrower one, and nothing before the first reading.
 * The browser evaluates the container query on the probe, so the breakpoint exists in CSS only.
 */
export function ContainerViewSwitch({
  className,
  "data-slot": dataSlot = "container-view-switch",
  breakpoint = "3xl",
  narrowView,
  wideView,
}: ContainerViewSwitchProps): ReactElement {
  const [probeRef, wide] = useIsDisplayed<HTMLDivElement>();

  return (
    <div data-slot={dataSlot} className={cn("@container", className)}>
      <div ref={probeRef} data-slot={CONTAINER_VIEW_SWITCH_PROBE_SLOT} aria-hidden className={PROBE_CLASS_NAMES[breakpoint]} />
      {viewElement(wide, narrowView, wideView)}
    </div>
  );
}

function viewElement(wide: boolean | undefined, narrowView: ReactElement, wideView: ReactElement): ReactElement | null {
  switch (wide) {
    case true:
      return wideView;
    case false:
      return narrowView;
    case undefined:
      return null;
    default:
      throw new Error(`Unexpected value in Switch Statement: ${String(wide)}`);
  }
}
