/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { RemoveButton } from "./RemoveButton";

/**
 * Tests
 */

describe("RemoveButton", () => {
  it("names the entry it removes and removes it on a click", () => {
    const onRemove = vi.fn();
    render(<RemoveButton label="Remove label ci" onRemove={onRemove} />);

    fireEvent.click(screen.getByRole("button", { name: "Remove label ci" }));

    expect(onRemove).toHaveBeenCalledOnce();
  });

  it("keeps the click from the element around it, such as a clickable row", () => {
    const onRow = vi.fn();
    render(
      <div onClick={onRow}>
        <RemoveButton label="Remove" onRemove={() => {}} />
      </div>,
    );

    fireEvent.click(screen.getByRole("button", { name: "Remove" }));

    expect(onRow).not.toHaveBeenCalled();
  });
});
