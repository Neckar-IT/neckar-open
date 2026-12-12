/**
 * Short contextual label that appears near a trigger element on hover or focus.
 */

import { TooltipTrigger as ShadcnTooltipTrigger } from "@neckar-hub/typescript-react-ui-primitives/ui/tooltip";
import { cn } from "cn";
import { Tooltip as TooltipPrimitive } from "radix-ui";

export { Tooltip, TooltipProvider } from "@neckar-hub/typescript-react-ui-primitives/ui/tooltip";

/**
 * Trigger outside the tab order: a dialog focuses its first focusable element on open, and a focused trigger opens its tooltip
 * over the dialog. With `asChild` the child element leaves the tab order as well; a caller passes `tabIndex={0}` to keep it.
 */
export function TooltipTrigger({ tabIndex = -1, ...props }: React.ComponentProps<typeof ShadcnTooltipTrigger>): React.ReactElement {
  return <ShadcnTooltipTrigger tabIndex={tabIndex} {...props} />;
}

/**
 * The tooltip surface in the colors of a popover: raised over the page in a dark theme as in a light one, with a border and a
 * soft shadow, fading and zooming in from the side of its trigger.
 */
export function TooltipContent({
  className,
  sideOffset = 4,
  children,
  ...props
}: React.ComponentProps<typeof TooltipPrimitive.Content>): React.ReactElement {
  return (
    <TooltipPrimitive.Portal>
      <TooltipPrimitive.Content
        className={cn(
          "bg-popover text-popover-foreground data-[side=bottom]:slide-in-from-top-1 data-[side=left]:slide-in-from-right-1 data-[side=right]:slide-in-from-left-1 data-[side=top]:slide-in-from-bottom-1 data-[state=delayed-open]:animate-in data-[state=delayed-open]:fade-in-0 data-[state=delayed-open]:zoom-in-95 data-open:animate-in data-open:fade-in-0 data-open:zoom-in-95 data-closed:animate-out data-closed:fade-out-0 data-closed:zoom-out-95 z-50 inline-flex w-fit max-w-xs origin-(--radix-tooltip-content-transform-origin) items-center gap-1.5 rounded-md border px-2.5 py-1.5 text-xs shadow-lg shadow-black/25 has-data-[slot=kbd]:pr-1.5 **:data-[slot=kbd]:relative **:data-[slot=kbd]:isolate **:data-[slot=kbd]:z-50 **:data-[slot=kbd]:rounded-sm",
          className,
        )}
        data-slot="tooltip-content"
        sideOffset={sideOffset}
        {...props}
      >
        {children}
      </TooltipPrimitive.Content>
    </TooltipPrimitive.Portal>
  );
}
