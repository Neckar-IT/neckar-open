import { render } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import type { TableConfig } from "./DataTable";
import { SkeletonTable } from "./SkeletonTable";

interface Deployment {
  id: string;
  module: string;
}

const config: TableConfig<Deployment> = {
  columns: [{ id: "module", header: "Module", cell: (deployment) => deployment.module }],
};

describe("SkeletonTable", () => {
  it("adds the 2rem tone column of DataTable when rowTone is set", () => {
    const { container } = render(<SkeletonTable config={{ ...config, rowTone: () => "neutral" }} rowCount={2} />);

    expect([...container.querySelectorAll("col")].map((col) => col.style.width)).toEqual(["2rem", "100%"]);
    expect(container.querySelector("thead th")?.getAttribute("data-slot")).toBe("row-tone-header");
    expect(container.querySelectorAll("thead th")).toHaveLength(2);
    expect([...container.querySelectorAll("tbody tr")].map((row) => row.querySelector("td")?.getAttribute("data-slot"))).toEqual([
      "row-tone-cell",
      "row-tone-cell",
    ]);
    expect([...container.querySelectorAll("tbody tr")].map((row) => row.querySelectorAll("td").length)).toEqual([2, 2]);
  });

  it("renders only the configured columns without rowTone", () => {
    const { container } = render(<SkeletonTable config={config} rowCount={2} />);

    expect(container.querySelectorAll("col")).toHaveLength(1);
    expect(container.querySelectorAll("thead th")).toHaveLength(1);
  });
});
