import { act } from "@testing-library/react";
import { onTestFinished } from "vitest";
import { CONTAINER_VIEW_SWITCH_PROBE_SLOT } from "./container-view-switch/ContainerViewSwitch";

/** Selects the probe of every `ContainerViewSwitch`. */
export const CONTAINER_VIEW_SWITCH_PROBE_SELECTOR = `[data-slot="${CONTAINER_VIEW_SWITCH_PROBE_SLOT}"]`;

/**
 * Shows the narrow view of every `ContainerViewSwitch` rendered later in the test, where jsdom without Tailwind CSS shows the
 * wide view; `showWideView` and `showNarrowView` switch the view, as a container crossing the breakpoint does.
 */
export function stubContainerViewSwitches(): { showWideView: () => void; showNarrowView: () => void } {
  const hideProbe = document.createElement("style");
  hideProbe.textContent = `${CONTAINER_VIEW_SWITCH_PROBE_SELECTOR} { display: none; }`;
  document.head.append(hideProbe);
  const probeNotifiers = new Set<() => void>();
  const originalResizeObserver = globalThis.ResizeObserver;
  globalThis.ResizeObserver = class implements ResizeObserver {
    readonly #callback: ResizeObserverCallback;
    readonly #notifiers = new Set<() => void>();
    constructor(callback: ResizeObserverCallback) {
      this.#callback = callback;
    }
    observe(target: Element): void {
      if (!target.matches(CONTAINER_VIEW_SWITCH_PROBE_SELECTOR)) {
        return;
      }
      const notify = (): void => {
        this.#callback([], this);
      };
      this.#notifiers.add(notify);
      probeNotifiers.add(notify);
    }
    unobserve(): void {}
    disconnect(): void {
      this.#notifiers.forEach((notify) => {
        probeNotifiers.delete(notify);
      });
      this.#notifiers.clear();
    }
  };
  onTestFinished(() => {
    hideProbe.remove();
    globalThis.ResizeObserver = originalResizeObserver;
  });
  const notifyObservers = (): void => {
    act(() => {
      probeNotifiers.forEach((notify) => {
        notify();
      });
    });
  };
  return {
    showWideView: () => {
      hideProbe.remove();
      notifyObservers();
    },
    showNarrowView: () => {
      document.head.append(hideProbe);
      notifyObservers();
    },
  };
}
