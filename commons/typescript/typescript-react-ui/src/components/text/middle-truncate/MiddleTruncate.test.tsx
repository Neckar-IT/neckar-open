/**
 * Imports
 */

import { act, cleanup, render, screen } from "@test/test-utils";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { TooltipProvider } from "../../primitives/tooltip";
import { MiddleTruncate } from "./MiddleTruncate";

/**
 * Tests
 */

/** Width of one character in the mocked canvas: the text `neckar-hub.agent.3` measures 108 px. */
const CharacterWidth = 6;

let lineWidth = 0;
/** The callbacks of the connected observers, each with the element it observes. */
const observed = new Map<() => void, Element>();

beforeEach(() => {
  vi.spyOn(HTMLElement.prototype, "getBoundingClientRect").mockImplementation(() => DOMRect.fromRect({ width: lineWidth, height: 16 }));
  vi.spyOn(HTMLCanvasElement.prototype, "getContext").mockReturnValue({
    font: "",
    letterSpacing: "0px",
    measureText: (text: string) => ({ width: Array.from(text).length * CharacterWidth }),
  } as unknown as CanvasRenderingContext2D);
  vi.stubGlobal(
    "ResizeObserver",
    class {
      readonly #callback: () => void;
      constructor(callback: () => void) {
        this.#callback = callback;
      }
      observe(target: Element): void {
        observed.set(this.#callback, target);
      }
      unobserve(): void {}
      disconnect(): void {
        observed.delete(this.#callback);
      }
    },
  );
});

afterEach(() => {
  observed.clear();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

function renderLine(width: number, text: string = "neckar-hub.agent.3"): (text: string) => void {
  lineWidth = width;
  const { rerender } = render(
    <TooltipProvider>
      <MiddleTruncate text={text} />
    </TooltipProvider>,
  );
  return (next) =>
    rerender(
      <TooltipProvider>
        <MiddleTruncate text={next} />
      </TooltipProvider>,
    );
}

/** Resizes the line of the text that is shown; only an observer of that line gets notified. */
function resizeLine(width: number): void {
  lineWidth = width;
  act(() =>
    observed.forEach((target, callback) => {
      if (target.matches("[data-slot=overflow-tooltip] > span")) {
        callback();
      }
    }),
  );
}

function tooltipTriggerOf(shown: string): HTMLElement {
  const trigger = screen.getByText(shown).closest<HTMLElement>("[data-slot=overflow-tooltip]");
  if (trigger === null) {
    throw new Error(`the line "${shown}" has no tooltip trigger`);
  }
  return trigger;
}

describe("MiddleTruncate", () => {
  it("shows a text that fits in full", () => {
    renderLine(108);

    expect(screen.getByText("neckar-hub.agent.3")).not.toHaveAttribute("aria-hidden");
    expect(screen.queryByText(/…/)).toBeNull();
  });

  it("keeps start and end of a text that is too wide and reads the full text to a screen reader", () => {
    renderLine(54);

    expect(screen.getByText("neck…nt.3")).toHaveAttribute("aria-hidden", "true");
    expect(screen.getByText("neckar-hub.agent.3").closest("[aria-hidden]")).toBeNull();
  });

  it("shows the full text in the tooltip of a cut line", async () => {
    renderLine(54);

    await act(async () => tooltipTriggerOf("neck…nt.3").focus());

    expect(await screen.findByRole("tooltip")).toHaveTextContent("neckar-hub.agent.3");
  });

  it("keeps the tooltip closed while the text fits", async () => {
    renderLine(108);

    await act(async () => tooltipTriggerOf("neckar-hub.agent.3").focus());

    expect(screen.queryByRole("tooltip")).toBeNull();
  });

  it("disconnects its observer when the text changes and when it unmounts", () => {
    const changeText = renderLine(54);
    changeText("agents-tracking-rework");
    expect(observed.size).toBe(1);

    cleanup();

    expect(observed.size).toBe(0);
  });

  it("cuts again when the line changes its width", () => {
    renderLine(108);

    resizeLine(54);
    expect(screen.getByText("neck…nt.3")).toBeInTheDocument();

    resizeLine(84);
    expect(screen.getByText("neckar…agent.3")).toBeInTheDocument();
  });

  it("keeps the full text while the line has no width", () => {
    renderLine(0);

    expect(screen.getByText("neckar-hub.agent.3")).not.toHaveAttribute("aria-hidden");
    expect(screen.queryByText(/…/)).toBeNull();
  });

  it("counts a text within a fraction of a pixel of the line as fitting", () => {
    renderLine(107.6);

    expect(screen.getByText("neckar-hub.agent.3")).not.toHaveAttribute("aria-hidden");
    expect(screen.queryByText(/…/)).toBeNull();
  });

  it("cuts a text wider than the line by more than a fraction of a pixel", () => {
    renderLine(107.4);

    expect(screen.getByText("neckar-h….agent.3")).toBeInTheDocument();
  });

  it("keeps the full text of a cut line in the attribute that gives the line its natural width", () => {
    renderLine(54);

    expect(document.querySelector("[data-full-text]")).toHaveAttribute("data-full-text", "neckar-hub.agent.3");
  });

  it("cuts a new text for the same line", () => {
    const changeText = renderLine(54);

    changeText("agents-tracking-rework");

    expect(screen.getByText("agen…work")).toBeInTheDocument();
  });

  it("cuts the new text when the line changes its width after a text change", () => {
    const changeText = renderLine(54);
    changeText("agents-tracking-rework");

    resizeLine(84);

    expect(screen.getByText("agents…-rework")).toBeInTheDocument();
  });
});
