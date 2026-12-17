/**
 * Imports
 */

import { act, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { TooltipProvider } from "../../primitives/tooltip";
import { OverflowTooltip } from "./OverflowTooltip";

/**
 * Tests
 */

function renderLine(scrollWidth: number, scrollHeight: number = 20, clamp: string = "none") {
  vi.spyOn(HTMLElement.prototype, "scrollWidth", "get").mockReturnValue(scrollWidth);
  vi.spyOn(HTMLElement.prototype, "clientWidth", "get").mockReturnValue(100);
  vi.spyOn(HTMLElement.prototype, "scrollHeight", "get").mockReturnValue(scrollHeight);
  vi.spyOn(HTMLElement.prototype, "clientHeight", "get").mockReturnValue(20);
  render(
    <TooltipProvider>
      <OverflowTooltip content="Jeder Dienst läuft aus dem Repository provisioniert" delayDuration={0}>
        <span className="truncate" style={{ WebkitLineClamp: clamp }}>
          Jeder Dienst läuft …
        </span>
      </OverflowTooltip>
    </TooltipProvider>,
  );
  const line = screen.getByText("Jeder Dienst läuft …").parentElement;
  if (line === null) {
    throw new Error("the line has no wrapper");
  }
  return line;
}

describe("OverflowTooltip", () => {
  it("shows the full text when the line is cut", async () => {
    const line = renderLine(240);

    await act(async () => line.focus());

    expect(await screen.findByRole("tooltip")).toHaveTextContent("Jeder Dienst läuft aus dem Repository provisioniert");
  });

  it("shows the full text when a clamped text is cut in height", async () => {
    const line = renderLine(100, 40, "2");

    await act(async () => line.focus());

    expect(await screen.findByRole("tooltip")).toHaveTextContent("Jeder Dienst läuft aus dem Repository provisioniert");
  });

  it("shows the full text when the fitting line hides an element", async () => {
    const line = renderLine(100);
    line.append(Object.assign(document.createElement("span"), { hidden: true }));

    await act(async () => line.focus());

    expect(await screen.findByRole("tooltip")).toHaveTextContent("Jeder Dienst läuft aus dem Repository provisioniert");
  });

  it("stays closed while an element without a clamp overflows in height", async () => {
    const line = renderLine(100, 40);

    await act(async () => line.focus());

    expect(screen.queryByRole("tooltip")).toBeNull();
  });

  it("stays closed while the line fits", async () => {
    const line = renderLine(100);

    await act(async () => line.focus());

    expect(screen.queryByRole("tooltip")).toBeNull();
  });
});
