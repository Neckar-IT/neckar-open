/**
 * Imports
 */

import { TimelineNavParent } from "./TimelineNavParent";
import { type TimelineNavData } from "./TimelineNavTypes";

/**
 * Prop Types
 */

export interface TimelineNavProps {
  className: string | undefined;
  "data-slot"?: string;
  data: TimelineNavData;
}

/**
 * This component can display a series of steps in a timeline and allows navigation between the steps.
 */

export function TimelineNav(props: TimelineNavProps): React.ReactElement {
  const { "data-slot": dataSlot = "timeline-nav" } = props;
  return (
    <div data-slot={dataSlot} className={props.className}>
      {props.data.map((parent, index) => (
        <TimelineNavParent
          key={index}
          firstElement={index === 0}
          lastElement={index === props.data.length - 1}
          leafs={parent.leafs}
          status={parent.status}
          title={parent.title}
        />
      ))}
    </div>
  );
}
