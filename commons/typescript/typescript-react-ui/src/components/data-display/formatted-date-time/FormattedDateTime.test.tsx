import { render } from "@test/test-utils";
import { afterEach, describe, expect, it, vi } from "vitest";
import { FormattedDateTime } from "./FormattedDateTime";

describe("FormattedDateTime", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("formats in the given time zone instead of the time zone of the browser", () => {
    vi.stubEnv("TZ", "America/New_York");
    expect(new Date("2026-12-03T10:00:00Z").getHours()).toBe(5);

    const { container } = render(<FormattedDateTime date="2026-12-03T10:00:00Z" timeZone="Europe/Berlin" />);
    expect(container.textContent).toMatch(/11:00/);
  });

  it("formats a wire-shaped Instant string", () => {
    const { container } = render(<FormattedDateTime date="2026-04-01T08:30:00Z" />);
    const text = container.textContent ?? "";
    expect(text).toMatch(/2026/);
    expect(text).toMatch(/04|4\b|Apr/);
  });

  it("formats a Date instance", () => {
    const { container } = render(<FormattedDateTime date={new Date(Date.UTC(2026, 3, 1, 8, 30))} />);
    expect(container.textContent ?? "").toMatch(/2026/);
  });

  it("renders nothing when date is null or undefined", () => {
    const nullResult = render(<FormattedDateTime date={null} />);
    expect(nullResult.container.textContent).toBe("");

    const undefinedResult = render(<FormattedDateTime date={undefined} />);
    expect(undefinedResult.container.textContent).toBe("");
  });
});
