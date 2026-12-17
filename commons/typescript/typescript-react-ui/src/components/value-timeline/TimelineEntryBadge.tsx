import { ValueTimelineEntryStatus } from "@neckar-hub/typescript-utils/openapi-types";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { Badge } from "../primitives/badge";

interface TimelineEntryBadgeProps {
  status: ValueTimelineEntryStatus;
  className?: string;
  "data-slot"?: string;
}

const variantByStatus: Record<ValueTimelineEntryStatus, "secondary" | "default" | "outline"> = {
  [ValueTimelineEntryStatus.Past]: "secondary",
  [ValueTimelineEntryStatus.Current]: "default",
  [ValueTimelineEntryStatus.Future]: "outline",
};

export function TimelineEntryBadge({
  status,
  className,
  "data-slot": dataSlot = "timeline-entry-badge",
}: TimelineEntryBadgeProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  return (
    <Badge data-slot={dataSlot} data-keep-width variant={variantByStatus[status]} className={className}>
      {t(`enums.ValueTimelineEntryStatus.${status}`)}
    </Badge>
  );
}
