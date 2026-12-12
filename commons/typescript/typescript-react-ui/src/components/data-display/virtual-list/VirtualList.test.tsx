/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { VirtualList } from "./VirtualList";

/**
 * Tests
 */

describe("VirtualList", () => {
  it("mounts only the rows in view and keeps the scroll height of the whole list", () => {
    render(
      <VirtualList
        count={10_000}
        label="Rows"
        renderRow={(position) => <li key={position}>Row {position}</li>}
        reveal={null}
        rowHeight={20}
      />,
    );

    const rows = screen.getAllByText(/^Row /);
    expect(rows.length).toBeLessThan(100);
    expect(screen.getByText("Row 0")).toBeInTheDocument();
    const spacers = screen.getByRole("list", { name: "Rows" }).querySelectorAll("li[aria-hidden=true]");
    expect((spacers[1] as HTMLElement).style.height).toBe(`${(10_000 - rows.length) * 20}px`);
  });
});
