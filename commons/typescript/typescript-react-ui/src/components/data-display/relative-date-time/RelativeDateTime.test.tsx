import { NowProvider, nowMockedValue } from "@neckar-hub/typescript-react-utils/providers";
import { render } from "@test/test-utils";
import type { ReactElement } from "react";
import { describe, expect, it } from "vitest";
import { formattedDateTimeOf } from "../dataDisplayTestSupport";
import { RelativeDateTime } from "./RelativeDateTime";

const millisPerDay = 24 * 60 * 60 * 1000;

function daysAgo(days: number): Date {
  return new Date(nowMockedValue.getTime() - days * millisPerDay);
}

function renderAtMockedNow(ui: ReactElement): HTMLElement {
  return render(<NowProvider value={nowMockedValue}>{ui}</NowProvider>).container;
}

function relativeSpanOf(container: HTMLElement): Element | null {
  return container.querySelector('[data-slot="relative-date-time-relative"]');
}

describe("RelativeDateTime", () => {
  it("shows the time relative to the now of NowProvider above the absolute date and time", () => {
    const date = daysAgo(10);
    const container = renderAtMockedNow(<RelativeDateTime date={date} />);

    expect(relativeSpanOf(container)?.textContent).toMatch(/\b10\b/);
    expect(container.querySelector('[data-slot="relative-date-time-absolute"]')?.textContent).toBe(formattedDateTimeOf(date.toISOString()));
  });

  it("accepts a wire-shaped Instant string", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(10).toISOString()} />);

    expect(relativeSpanOf(container)?.textContent).toMatch(/\b10\b/);
  });

  it("colors the relative time in text-state-warning once the date is older than staleAfter", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(40)} staleAfter={{ days: 30 }} />);

    expect(relativeSpanOf(container)?.className).toContain("text-state-warning");
    expect(container.querySelector('[data-slot="relative-date-time"]')?.hasAttribute("data-stale")).toBe(true);
  });

  it("keeps the default color for a date exactly as old as staleAfter", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(30)} staleAfter={{ days: 30 }} />);

    expect(relativeSpanOf(container)?.className).not.toContain("text-state-warning");
  });

  it("adds the hours of staleAfter to its days", () => {
    const halfAnHourPastOneDay = new Date(daysAgo(1).getTime() - millisPerDay / 48);
    const container = renderAtMockedNow(<RelativeDateTime date={halfAnHourPastOneDay} staleAfter={{ days: 1, hours: 1 }} />);

    expect(relativeSpanOf(container)?.className).not.toContain("text-state-warning");
  });

  it("keeps the default color for a date younger than staleAfter", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(10)} staleAfter={{ days: 30 }} />);

    expect(relativeSpanOf(container)?.className).not.toContain("text-state-warning");
    expect(container.querySelector('[data-slot="relative-date-time"]')?.hasAttribute("data-stale")).toBe(false);
  });

  it("keeps the default color for a date in the future", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(-10)} staleAfter={{}} />);

    expect(relativeSpanOf(container)?.className).not.toContain("text-state-warning");
  });

  it("keeps the default color without staleAfter", () => {
    const container = renderAtMockedNow(<RelativeDateTime date={daysAgo(400)} />);

    expect(relativeSpanOf(container)?.className).not.toContain("text-state-warning");
  });

  it.each([null, undefined])("renders NoValue under its own slot for %s", (date) => {
    const container = renderAtMockedNow(<RelativeDateTime date={date} />);

    expect(container.querySelector('[data-slot="relative-date-time"]')?.textContent).toBe("-");
    expect(relativeSpanOf(container)).toBeNull();
  });
});
