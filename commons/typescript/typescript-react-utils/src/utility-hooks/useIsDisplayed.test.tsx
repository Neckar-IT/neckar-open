import { act, render, screen } from "@testing-library/react";
import { describe, expect, it, onTestFinished } from "vitest";
import { useIsDisplayed } from "./useIsDisplayed";

function DisplayedProbe({ hidden }: { hidden: boolean }): React.ReactElement {
  const [probeRef, displayed] = useIsDisplayed<HTMLDivElement>();
  return (
    <>
      <div ref={probeRef} style={{ display: hidden ? "none" : "block" }} />
      <output>{String(displayed)}</output>
    </>
  );
}

/** Replaces the `ResizeObserver` for this test; `notifyObservers` calls the callback of every connected observer. */
function stubResizeObserver(): { notifyObservers: () => void; connectedObservers: () => number } {
  const callbacks = new Set<() => void>();
  const originalResizeObserver = globalThis.ResizeObserver;
  globalThis.ResizeObserver = class implements ResizeObserver {
    readonly #notify: () => void;
    constructor(callback: ResizeObserverCallback) {
      this.#notify = () => {
        callback([], this);
      };
    }
    observe(): void {
      callbacks.add(this.#notify);
    }
    unobserve(): void {}
    disconnect(): void {
      callbacks.delete(this.#notify);
    }
  };
  onTestFinished(() => {
    globalThis.ResizeObserver = originalResizeObserver;
  });
  return {
    notifyObservers: () => {
      act(() => {
        callbacks.forEach((notify) => {
          notify();
        });
      });
    },
    connectedObservers: () => callbacks.size,
  };
}

describe("useIsDisplayed", () => {
  it("reads a displayed element on mount", () => {
    stubResizeObserver();
    render(<DisplayedProbe hidden={false} />);

    expect(screen.getByRole("status")).toHaveTextContent("true");
  });

  it("reads an element with display none on mount", () => {
    stubResizeObserver();
    render(<DisplayedProbe hidden />);

    expect(screen.getByRole("status")).toHaveTextContent("false");
  });

  it("reads the element again when the ResizeObserver reports a change", () => {
    const { notifyObservers } = stubResizeObserver();
    const { rerender } = render(<DisplayedProbe hidden={false} />);

    // The rerender changes the style without a report, so only the report updates the value.
    rerender(<DisplayedProbe hidden />);
    expect(screen.getByRole("status")).toHaveTextContent("true");
    notifyObservers();
    expect(screen.getByRole("status")).toHaveTextContent("false");
  });

  it("disconnects the ResizeObserver when the element unmounts", () => {
    const { connectedObservers } = stubResizeObserver();
    const { unmount } = render(<DisplayedProbe hidden={false} />);
    expect(connectedObservers()).toBe(1);

    unmount();

    expect(connectedObservers()).toBe(0);
  });
});
