import { cn } from "cn";
import { ChevronRightIcon } from "lucide-react";
import { CollapsibleTrigger } from "../../primitives/collapsible";

interface CollapsibleChevronTriggerProps extends React.PropsWithChildren {
  className?: string;
  "data-slot"?: string;
}

/** Trigger of a `Collapsible` with a chevron in front of its label that turns by 90 degrees while the content is open. */
export function CollapsibleChevronTrigger({
  children,
  className,
  "data-slot": dataSlot = "collapsible-chevron-trigger",
}: CollapsibleChevronTriggerProps): React.ReactElement {
  return (
    <CollapsibleTrigger data-slot={dataSlot} className={cn("group flex items-center gap-1.5 hover:cursor-pointer", className)}>
      <ChevronRightIcon className="h-4 w-4 transition-transform duration-200 group-data-[state=open]:rotate-90" />
      {children}
    </CollapsibleTrigger>
  );
}
