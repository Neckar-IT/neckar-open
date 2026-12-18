import { render } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { stubContainerViewSwitches } from "../../layout/layoutTestSupport";
import { RESPONSIVE_TABLE_CARDS_SELECTOR } from "../dataDisplayTestSupport";
import type { ResponsiveTableConfig } from "./ResponsiveTable";
import { SkeletonResponsiveTable } from "./SkeletonResponsiveTable";

interface Place {
  id: string;
  name: string;
}

const placeConfig: ResponsiveTableConfig<Place> = {
  columns: [{ id: "name", header: "Name", viewOnMobile: "primary-header", cell: (item) => item.name }],
};

describe("SkeletonResponsiveTable", () => {
  it("renders only the skeleton table in a container from 48rem on", () => {
    const { container } = render(<SkeletonResponsiveTable config={placeConfig} rowCount={3} />);

    expect(container.querySelectorAll("tbody tr")).toHaveLength(3);
    expect(container.querySelector(RESPONSIVE_TABLE_CARDS_SELECTOR)).toBeNull();
  });

  it("renders only the skeleton cards in a container narrower than 48rem", () => {
    stubContainerViewSwitches();
    const { container } = render(<SkeletonResponsiveTable config={placeConfig} rowCount={3} />);

    expect(container.querySelector("table")).toBeNull();
    expect(container.querySelector(RESPONSIVE_TABLE_CARDS_SELECTOR)?.children).toHaveLength(3);
  });

  it("gives every skeleton card the transparent tone border of a neutral card when rowTone is set", () => {
    stubContainerViewSwitches();
    const { container } = render(<SkeletonResponsiveTable config={{ ...placeConfig, rowTone: () => "neutral" }} rowCount={2} />);

    const cards = [...(container.querySelector(RESPONSIVE_TABLE_CARDS_SELECTOR)?.children ?? [])];
    expect(cards.map((card) => card.className.includes("border-l-4 border-l-transparent"))).toEqual([true, true]);
  });
});
