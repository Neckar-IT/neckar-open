import { NowProvider } from "@neckar-hub/typescript-react-utils/providers";
import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { FilterByDateRange, type FilterByDateRangeProps, type OpenDateRange } from "./Filter";
import { type DateRangePreset, last7Days, last30Days, next7Days, next30Days, thisMonth } from "./presets";

const tomorrow: DateRangePreset = {
  label: "Tomorrow",
  range: (today) => {
    const day = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1);
    return { from: day, to: day };
  },
};

function renderPanel(props: Partial<FilterByDateRangeProps> = {}): (value: OpenDateRange) => void {
  const onChange = vi.fn<(value: OpenDateRange) => void>();
  render(
    <NowProvider value={new Date(2026, 11, 3, 14, 30)}>
      <FilterByDateRange form="Panel" label="Deadline" value={{}} onChange={onChange} {...props} />
    </NowProvider>,
  );
  return onChange;
}

const presetNames = ["Last 7 days", "Last 30 days", "Next 7 days", "Next 30 days", "This month"];

function shownPresets(): string[] {
  return presetNames.filter((name) => screen.queryByRole("button", { name }) !== null);
}

describe("FilterByDateRange", () => {
  it("shows the past presets and the month by default", () => {
    renderPanel();

    expect(shownPresets()).toEqual(["Last 7 days", "Last 30 days", "This month"]);
  });

  it("shows only the declared presets", () => {
    renderPanel({ presets: [next7Days, next30Days, thisMonth] });

    expect(shownPresets()).toEqual(["Next 7 days", "Next 30 days", "This month"]);
  });

  it("shows no preset for an empty list and for a one-sided bound", () => {
    renderPanel({ presets: [] });
    renderPanel({ bounds: "Lower" });

    expect(shownPresets()).toEqual([]);
  });

  it.each<{ name: string; preset: DateRangePreset; from: Date; to: Date }>([
    { name: "Last 7 days", preset: last7Days, from: new Date(2026, 10, 27), to: new Date(2026, 11, 3) },
    { name: "Last 30 days", preset: last30Days, from: new Date(2026, 10, 4), to: new Date(2026, 11, 3) },
    { name: "Next 7 days", preset: next7Days, from: new Date(2026, 11, 3), to: new Date(2026, 11, 9) },
    { name: "Next 30 days", preset: next30Days, from: new Date(2026, 11, 3), to: new Date(2027, 0, 1) },
    { name: "This month", preset: thisMonth, from: new Date(2026, 11, 1), to: new Date(2026, 11, 31) },
    { name: "Tomorrow", preset: tomorrow, from: new Date(2026, 11, 4), to: new Date(2026, 11, 4) },
  ])("sets the range of the preset $name against the injected today", async ({ name, preset, from, to }) => {
    const onChange = renderPanel({ presets: [preset] });

    await userEvent.click(screen.getByRole("button", { name }));

    expect(onChange).toHaveBeenCalledWith({ from, to });
  });
});
