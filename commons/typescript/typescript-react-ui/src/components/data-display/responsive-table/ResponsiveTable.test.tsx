import { render } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { stubContainerViewSwitches } from "../../layout/layoutTestSupport";
import { RESPONSIVE_TABLE_CARDS_SELECTOR } from "../dataDisplayTestSupport";
import { ResponsiveTable, type ResponsiveTableConfig } from "./ResponsiveTable";

interface Place {
  id: string;
  name: string;
  address: string;
}

const places: Place[] = [{ id: "p1", name: "Musterhaus", address: "Musterstr. 12, 12345 Musterstadt" }];

const placeConfig: ResponsiveTableConfig<Place> = {
  columns: [
    { id: "name", header: "Name", viewOnMobile: "primary-header", cell: (item) => item.name },
    { id: "address", header: "Adresse", cell: (item) => item.address },
  ],
};

const twoPlaces: Place[] = [...places, { id: "p2", name: "Zweithaus", address: "Andere Str. 3" }];

const firstPlaceBoldConfig: ResponsiveTableConfig<Place> = {
  ...placeConfig,
  rowClassName: (item) => (item.id === "p1" ? "font-semibold" : undefined),
};

const withEmptyColumnConfig: ResponsiveTableConfig<Place> = {
  columns: [...placeConfig.columns, { id: "amount", header: "Menge", cell: () => null }],
};

describe("ResponsiveTable", () => {
  it("renders only the table in a container from 48rem on", () => {
    const { container } = render(<ResponsiveTable data={places} config={placeConfig} />);

    expect(container.querySelector("table")).not.toBeNull();
    expect(container.textContent.match(/Musterhaus/g)).toHaveLength(1);
  });

  it("renders only the cards in a container narrower than 48rem", () => {
    stubContainerViewSwitches();
    const { container } = render(<ResponsiveTable data={places} config={placeConfig} />);

    expect(container.querySelector("table")).toBeNull();
    expect(container.textContent.match(/Musterhaus/g)).toHaveLength(1);
  });

  it("puts rowClassName on the table row, per item", () => {
    const { container } = render(<ResponsiveTable data={twoPlaces} config={firstPlaceBoldConfig} />);

    const rows = [...container.querySelectorAll("tbody tr")];
    expect(rows[0]?.className).toContain("font-semibold");
    expect(rows[1]?.className).not.toContain("font-semibold");
  });

  it("puts rowClassName on the card, per item", () => {
    stubContainerViewSwitches();
    const { container } = render(<ResponsiveTable data={twoPlaces} config={firstPlaceBoldConfig} />);

    const cards = [...container.querySelectorAll(`${RESPONSIVE_TABLE_CARDS_SELECTOR} > *`)];
    expect(cards[0]?.className).toContain("font-semibold");
    expect(cards[1]?.className).not.toContain("font-semibold");
  });

  it("leaves out the card's label for a column that renders nothing for this item", () => {
    stubContainerViewSwitches();
    const { container } = render(<ResponsiveTable data={places} config={withEmptyColumnConfig} />);

    expect(container.textContent).toContain("Adresse");
    expect(container.textContent).not.toContain("Menge");
  });

  it("keeps the table cell for a column that renders nothing for this item", () => {
    const { container } = render(<ResponsiveTable data={places} config={withEmptyColumnConfig} />);

    expect(container.querySelectorAll("tbody tr td")).toHaveLength(3);
  });
});
