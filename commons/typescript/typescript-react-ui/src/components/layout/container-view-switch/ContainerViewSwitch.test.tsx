import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { stubContainerViewSwitches } from "../layoutTestSupport";
import { CONTAINER_VIEW_SWITCH_PROBE_SLOT, ContainerViewSwitch } from "./ContainerViewSwitch";

function renderSwitch(): HTMLElement {
  return render(<ContainerViewSwitch narrowView={<p>Narrow</p>} wideView={<p>Wide</p>} />).container;
}

describe("ContainerViewSwitch", () => {
  it("evaluates the breakpoint 3xl without a breakpoint prop", () => {
    const container = renderSwitch();

    expect(container.querySelector(`[data-slot="${CONTAINER_VIEW_SWITCH_PROBE_SLOT}"]`)).toHaveClass("hidden", "@3xl:block");
  });

  it("renders only the wide view in a container from the breakpoint on", () => {
    renderSwitch();

    expect(screen.getByText("Wide")).toBeInTheDocument();
    expect(screen.queryByText("Narrow")).toBeNull();
  });

  it("renders only the narrow view in a container narrower than the breakpoint", () => {
    stubContainerViewSwitches();
    renderSwitch();

    expect(screen.getByText("Narrow")).toBeInTheDocument();
    expect(screen.queryByText("Wide")).toBeNull();
  });

  it("switches the view when the container width crosses the breakpoint", () => {
    const containerQuery = stubContainerViewSwitches();
    renderSwitch();
    expect(screen.queryByText("Wide")).toBeNull();

    containerQuery.showWideView();
    expect(screen.getByText("Wide")).toBeInTheDocument();
    expect(screen.queryByText("Narrow")).toBeNull();

    // A resize that keeps the container from the breakpoint on keeps the wide view.
    containerQuery.showWideView();
    expect(screen.getByText("Wide")).toBeInTheDocument();

    containerQuery.showNarrowView();
    expect(screen.getByText("Narrow")).toBeInTheDocument();
    expect(screen.queryByText("Wide")).toBeNull();
  });
});
