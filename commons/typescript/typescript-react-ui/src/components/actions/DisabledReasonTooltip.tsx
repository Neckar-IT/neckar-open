import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from "@neckar-hub/typescript-react-ui/overlays";
import { isDefined } from "@neckar-hub/typescript-utils/lang";
import { cn } from "cn";

interface DisabledReasonTooltipProps {
  /** Why the wrapped button is disabled; `undefined` renders the button alone. */
  reason: React.ReactNode;
  children: React.ReactElement;
  /** Classes of the wrapper that holds the tooltip; without a reason there is no wrapper. */
  className?: string;
  "data-slot"?: string;
}

export function DisabledReasonTooltip({
  reason,
  children,
  className,
  "data-slot": dataSlot = "disabled-reason-tooltip",
}: DisabledReasonTooltipProps): React.ReactElement {
  if (!isDefined(reason)) {
    return children;
  }
  // A disabled button fires no pointer events, so the tooltip hangs on a wrapper the button fills; the own provider keeps
  // the button usable in an app that mounts none.
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild tabIndex={0}>
          <span data-slot={dataSlot} className={cn("inline-flex *:flex-1", className)}>
            {children}
          </span>
        </TooltipTrigger>
        <TooltipContent>{reason}</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}
