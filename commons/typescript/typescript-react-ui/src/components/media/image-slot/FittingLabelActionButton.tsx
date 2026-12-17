import { isDefined } from "@neckar-hub/typescript-utils/lang";
import { cn } from "cn";
import { useCallback, useState } from "react";
import type { Action } from "../../actions/Action";
import { useActionState } from "../../actions/useActionState";
import { Button } from "../../primitives/button";
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from "../../primitives/tooltip";

interface FittingLabelActionButtonProps {
  action: Action;
  className?: string | undefined;
  "data-slot"?: string;
}

/**
 * Button for one `Action` that always shows the icon, centered, and the label beside it only while the label fits whole;
 * a label that does not fit is the tooltip instead. Every button is outlined, so a group of them reads as one control; a
 * destructive action colors only its icon and label. A lock or `disabled` from `useActionState` disables it, and the disabled
 * reason, where there is one, is the tooltip.
 */
// The label wraps onto a second line that the one-line box clips, so it is shown whole or not at all, never truncated.
// `aria-disabled` in place of `disabled` keeps hover and focus, so the tooltip opens without a wrapper that would leave the
// button group.
export function FittingLabelActionButton({
  action,
  className,
  "data-slot": dataSlot = "fitting-label-action-button",
}: FittingLabelActionButtonProps): React.ReactElement | null {
  const state = useActionState(action);
  const [labelClipped, setLabelClipped] = useState(false);
  const [tooltipOpen, setTooltipOpen] = useState(false);

  // A ref callback, so the observer follows the line wherever React mounts it.
  const observeLine = useCallback((line: HTMLSpanElement) => {
    const measure = () => {
      const label = line.lastElementChild as HTMLElement;
      setLabelClipped(label.offsetTop + label.offsetHeight > line.clientHeight);
    };
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(line);
    return () => observer.disconnect();
  }, []);

  if (action.hidden) {
    return null;
  }

  const tooltip = state.disabled && isDefined(state.disabledReason) ? state.disabledReason : labelClipped ? action.label : undefined;

  return (
    <TooltipProvider>
      <Tooltip open={isDefined(tooltip) && tooltipOpen} onOpenChange={setTooltipOpen}>
        <TooltipTrigger asChild tabIndex={0}>
          <Button
            data-slot={dataSlot}
            variant="outline"
            onClick={state.blocked ? undefined : action.onTrigger}
            aria-disabled={state.disabled || undefined}
            loading={state.loading}
            className={cn(
              "min-w-0 aria-disabled:cursor-not-allowed aria-disabled:opacity-50",
              { "text-destructive hover:text-destructive": action.variant === "destructive" },
              className,
            )}
          >
            {/* `relative` makes the line the label's offsetParent, which the measurement reads. */}
            <span ref={observeLine} className="relative flex h-5 min-w-0 flex-wrap items-center justify-center gap-x-1.5 overflow-hidden">
              <span className="flex h-5 items-center">{action.icon}</span>
              <span>{action.label}</span>
            </span>
          </Button>
        </TooltipTrigger>
        <TooltipContent>{tooltip}</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}
