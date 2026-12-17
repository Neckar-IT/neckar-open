/**
 * Imports
 */

import { cn } from "cn";
import { TimelineNavLineAfter } from "./TimelineNavLines";

/**
 * Prop Types
 */

interface TimelineNavEmptyParallelLeafProps {
  thisLeaf: "parallel-left" | "parallel-right";
  nextLeaf: "none" | "regular" | "parallel-left" | "parallel-right";
  className?: string | undefined;
  "data-slot"?: string;
}

/**
 * Component that only displays a line for when one side of the parallel leafs is shorter than the other
 */

export function TimelineNavEmptyParallelLeaf(props: TimelineNavEmptyParallelLeafProps): React.ReactElement {
  const { className, "data-slot": dataSlot = "timeline-nav-empty-parallel-leaf" } = props;
  return (
    <div data-slot={dataSlot} className={cn("shrink-0", className)}>
      <div className="bg-border ml-[15px] h-[30px] w-px" />
      <TimelineNavLineAfter nextLeaf={props.nextLeaf} thisLeaf={props.thisLeaf} />
    </div>
  );
}
