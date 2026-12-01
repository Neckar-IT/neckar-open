import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { RefreshCwIcon } from "lucide-react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ActionLockProvider } from "../../actions/ActionLockProvider";
import { FittingLabelActionButton } from "./FittingLabelActionButton";

/**
 * Tests
 *
 * jsdom has no layout: each test sets the label's top edge and height and the line height that a browser would measure.
 */

const replace = { icon: <RefreshCwIcon />, label: "Replace", onTrigger: vi.fn() };

function layOut(labelTop: number, lineHeight: number): void {
  vi.spyOn(HTMLElement.prototype, "offsetTop", "get").mockReturnValue(labelTop);
  vi.spyOn(HTMLElement.prototype, "offsetHeight", "get").mockReturnValue(lineHeight);
  vi.spyOn(HTMLElement.prototype, "clientHeight", "get").mockReturnValue(lineHeight);
}

afterEach(() => {
  vi.restoreAllMocks();
});

describe("FittingLabelActionButton", () => {
  it("shows no tooltip while the label fits", async () => {
    layOut(0, 20);
    render(<FittingLabelActionButton action={replace} />);

    await userEvent.setup().tab();

    expect(screen.getByRole("button", { name: "Replace" })).toHaveFocus();
    expect(screen.queryByRole("tooltip")).not.toBeInTheDocument();
  });

  it("names the label as tooltip once the label wraps out of the line", async () => {
    layOut(20, 20);
    render(<FittingLabelActionButton action={replace} />);

    await userEvent.setup().tab();

    expect(await screen.findByRole("tooltip")).toHaveTextContent("Replace");
  });

  it("triggers the action on a click", async () => {
    const onTrigger = vi.fn();
    render(<FittingLabelActionButton action={{ ...replace, onTrigger }} />);

    await userEvent.setup().click(screen.getByRole("button", { name: "Replace" }));

    expect(onTrigger).toHaveBeenCalledOnce();
  });

  it("ignores a click and names the lock reason as tooltip inside an ActionLockProvider", async () => {
    const onTrigger = vi.fn();
    render(
      <ActionLockProvider reason="Gerät offline">
        <FittingLabelActionButton action={{ ...replace, onTrigger }} />
      </ActionLockProvider>,
    );
    const user = userEvent.setup();

    await user.tab();
    expect(await screen.findByRole("tooltip")).toHaveTextContent("Gerät offline");

    await user.click(screen.getByRole("button", { name: "Replace" }));
    expect(screen.getByRole("button", { name: "Replace" })).toHaveAttribute("aria-disabled", "true");
    expect(onTrigger).not.toHaveBeenCalled();
  });

  it("names the clipped label as tooltip while disabled", async () => {
    layOut(20, 20);
    render(<FittingLabelActionButton action={{ ...replace, disabled: true }} />);

    await userEvent.setup().tab();

    expect(await screen.findByRole("tooltip")).toHaveTextContent("Replace");
  });
});
