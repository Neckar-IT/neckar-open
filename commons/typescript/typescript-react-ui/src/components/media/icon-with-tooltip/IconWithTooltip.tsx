import { cn } from "cn";
import { Tooltip, TooltipContent, TooltipTrigger } from "../../primitives/tooltip";

interface IconWithTooltipProps {
  children: React.ReactNode;
  tooltip: React.ReactNode;
  customIconSize?: boolean;
  className?: string;
  "data-slot"?: string;
}

/**
 * Renders the icon (in children) with a tooltip
 */
export function IconWithTooltip({
  children,
  tooltip: title,
  className,
  "data-slot": dataSlot = "icon-with-tooltip",
}: IconWithTooltipProps): React.ReactElement {
  return (
    <Tooltip>
      <TooltipTrigger asChild data-slot={dataSlot} className={cn("size-4 focus:outline-none", className)}>
        {children}
      </TooltipTrigger>
      <TooltipContent>{title}</TooltipContent>
    </Tooltip>
  );
}
