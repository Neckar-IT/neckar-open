import { render } from "@test/test-utils";
import { MemoryRouter } from "react-router";
import { describe, expect, it } from "vitest";
import { DataTable, type TableConfig } from "./DataTable";
import type { StateTone } from "./stateTone";

interface Deployment {
  id: string;
  module: string;
  tone: StateTone;
}

const deployments: Deployment[] = [
  { id: "d1", module: "deployments-ui", tone: "warning" },
  { id: "d2", module: "patterns-ui", tone: "neutral" },
];

const config: TableConfig<Deployment> = {
  rowTone: (deployment) => deployment.tone,
  rowClassName: (deployment) => (deployment.id === "d1" ? "font-semibold" : undefined),
  columns: [{ id: "module", header: "Module", cell: (deployment) => deployment.module }],
};

function bodyRowsOf(container: HTMLElement): HTMLTableRowElement[] {
  return [...container.querySelectorAll<HTMLTableRowElement>("tbody tr")];
}

describe("DataTable with rowTone", () => {
  it("puts a dot in the color of the tone in front of the configured columns", () => {
    const { container } = render(<DataTable data={deployments} config={config} />);

    const [warningRow] = bodyRowsOf(container);
    const firstCell = warningRow?.querySelector("td");
    expect(firstCell?.querySelector<HTMLElement>('[data-slot="color-dot"] > span')?.style.backgroundColor).toBe("var(--state-warning)");
    expect(warningRow?.querySelectorAll("td")).toHaveLength(2);
  });

  it("shows no dot for neutral", () => {
    const { container } = render(<DataTable data={deployments} config={config} />);

    const neutralRow = bodyRowsOf(container)[1];
    expect(neutralRow?.querySelector('[data-slot="color-dot"]')).toBeNull();
  });

  it("marks every row with its tone and keeps rowClassName", () => {
    const { container } = render(<DataTable data={deployments} config={config} />);

    const rows = bodyRowsOf(container);
    expect(rows.map((row) => row.dataset.tone)).toEqual(["warning", "neutral"]);
    expect(rows[0]?.className).toContain("font-semibold");
  });

  it("adds a 2rem column and an empty header in front of the configured columns", () => {
    const { container } = render(<DataTable data={deployments} config={config} />);

    expect(container.querySelector("col")?.style.width).toBe("2rem");
    expect(container.querySelector("thead th")?.getAttribute("data-slot")).toBe("row-tone-header");
  });

  it("puts the dot inside the row link", () => {
    const { container } = render(
      <MemoryRouter>
        <DataTable data={deployments} config={{ ...config, rowLink: (deployment) => `/deployments/${deployment.id}` }} />
      </MemoryRouter>,
    );

    const dot = bodyRowsOf(container)[0]?.querySelector('[data-slot="color-dot"]');
    const link = dot?.closest("a");
    expect(link?.getAttribute("href")).toBe("/deployments/d1");
    expect(link?.getAttribute("tabindex")).toBe("-1");
    expect(link?.getAttribute("aria-hidden")).toBe("true");
  });

  it("gives the tone cell no padding under a row link, so the row keeps the height of its link", () => {
    const { container } = render(
      <MemoryRouter>
        <DataTable data={deployments} config={{ ...config, rowLink: (deployment) => `/deployments/${deployment.id}` }} />
      </MemoryRouter>,
    );

    const cells = [...(bodyRowsOf(container)[0]?.querySelectorAll("td") ?? [])];
    expect(cells.map((cell) => cell.classList.contains("p-0"))).toEqual([true, true]);
  });

  it("renders neither tone column nor data-tone without rowTone", () => {
    const { container } = render(<DataTable data={deployments} config={{ columns: config.columns }} />);

    expect(container.querySelectorAll("col")).toHaveLength(1);
    expect(bodyRowsOf(container)[0]?.hasAttribute("data-tone")).toBe(false);
  });
});
