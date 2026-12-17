import { ValueTimelineEntryStatus } from "@neckar-hub/typescript-utils/openapi-types";
import type { TimelineEntryLike } from "./timeline.types";

/**
 * Classifies against the server's [currentValidFrom] alone, so the badge agrees with the status filter whatever the browser
 * clock says. `null` while no entry has taken effect: every entry is `Future`.
 */
export function classifyTimelineEntry(entry: TimelineEntryLike, currentValidFrom: string | null): ValueTimelineEntryStatus {
  if (currentValidFrom === null) {
    return ValueTimelineEntryStatus.Future;
  }
  const entryMs = new Date(entry.validFrom).getTime();
  const currentMs = new Date(currentValidFrom).getTime();
  if (entryMs > currentMs) {
    return ValueTimelineEntryStatus.Future;
  }
  if (entryMs === currentMs) {
    return ValueTimelineEntryStatus.Current;
  }
  return ValueTimelineEntryStatus.Past;
}
