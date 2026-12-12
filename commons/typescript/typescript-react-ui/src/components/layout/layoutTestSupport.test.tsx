import { describe, expect, it, onTestFinished, vi } from "vitest";
import { CONTAINER_VIEW_SWITCH_PROBE_SLOT } from "./container-view-switch/ContainerViewSwitch";
import { stubContainerViewSwitches } from "./layoutTestSupport";

describe("stubContainerViewSwitches", () => {
  it("notifies the observer of the probe and no observer of another element", () => {
    const containerQuery = stubContainerViewSwitches();
    const probe = document.createElement("div");
    probe.dataset.slot = CONTAINER_VIEW_SWITCH_PROBE_SLOT;
    const probeCallback = vi.fn();
    new ResizeObserver(probeCallback).observe(probe);
    const bodyCallback = vi.fn();
    new ResizeObserver(bodyCallback).observe(document.body);

    containerQuery.showWideView();

    expect(probeCallback).toHaveBeenCalledTimes(1);
    expect(bodyCallback).not.toHaveBeenCalled();
  });

  it("hands the ResizeObserver of the setup and a visible probe back after the test", () => {
    const setupResizeObserver = globalThis.ResizeObserver;
    // `onTestFinished` runs its callbacks in reverse order, so this check follows the restore of the stub.
    onTestFinished(() => {
      expect(globalThis.ResizeObserver).toBe(setupResizeObserver);
      const probe = document.createElement("div");
      probe.dataset.slot = CONTAINER_VIEW_SWITCH_PROBE_SLOT;
      document.body.append(probe);
      expect(getComputedStyle(probe).display).not.toBe("none");
      probe.remove();
    });

    stubContainerViewSwitches();

    expect(globalThis.ResizeObserver).not.toBe(setupResizeObserver);
  });
});
