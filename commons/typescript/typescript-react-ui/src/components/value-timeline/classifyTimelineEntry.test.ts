import { ValueTimelineEntryStatus } from "@neckar-hub/typescript-utils/openapi-types";
import { describe, expect, it } from "vitest";
import { classifyTimelineEntry } from "./classifyTimelineEntry";
import type { TimelineEntryLike } from "./timeline.types";

describe("classifyTimelineEntry", () => {
  const currentValidFrom = "2026-05-01T00:00:00Z";

  const entry = (validFrom: string): TimelineEntryLike => ({ validFrom });

  it("classifies the entry the response names as current, an earlier one as past and a later one as future", () => {
    expect(classifyTimelineEntry(entry("2026-05-01T00:00:00Z"), currentValidFrom)).toBe(ValueTimelineEntryStatus.Current);
    expect(classifyTimelineEntry(entry("2026-04-01T00:00:00Z"), currentValidFrom)).toBe(ValueTimelineEntryStatus.Past);
    expect(classifyTimelineEntry(entry("2026-07-01T00:00:00Z"), currentValidFrom)).toBe(ValueTimelineEntryStatus.Future);
  });

  it("classifies every entry as future while no entry has taken effect", () => {
    expect(classifyTimelineEntry(entry("2026-04-01T00:00:00Z"), null)).toBe(ValueTimelineEntryStatus.Future);
  });

  it("compares the instants, not their text", () => {
    expect(classifyTimelineEntry(entry("2026-05-01T00:00:00Z"), "2026-05-01T00:00:00.000Z")).toBe(ValueTimelineEntryStatus.Current);
  });
});
