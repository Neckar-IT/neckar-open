/**
 * Imports
 */

import { cn } from "cn";
import { AlertCircleIcon, CheckCircle2Icon, InfoIcon, PlayCircleIcon, StopCircleIcon } from "lucide-react";
import { type TimelineNavStatus } from "./TimelineNavTypes";

/**
 * Prop Types
 */

interface TimelineNavStatusIconProps {
  className?: string | undefined;
  "data-slot"?: string;
  status: TimelineNavStatus;
}

export function TimelineNavStatusIcon(props: TimelineNavStatusIconProps): React.ReactElement {
  const { "data-slot": dataSlot = "timeline-nav-status-icon" } = props;
  switch (props.status) {
    case "not-started":
      return <StopCircleIcon data-slot={dataSlot} className={cn("text-muted-foreground", props.className)} />;
    case "in-progress":
      return <PlayCircleIcon data-slot={dataSlot} className={cn("text-primary", props.className)} />;
    case "completed":
      return <CheckCircle2Icon data-slot={dataSlot} className={cn("text-state-success", props.className)} />;
    case "warning":
      return <InfoIcon data-slot={dataSlot} className={cn("text-state-warning", props.className)} />;
    case "error":
      return <AlertCircleIcon data-slot={dataSlot} className={cn("text-state-error", props.className)} />;
    default:
      throw new Error(`Unexpected value in Switch Statement: ${JSON.stringify(props.status)}`);
  }
}
