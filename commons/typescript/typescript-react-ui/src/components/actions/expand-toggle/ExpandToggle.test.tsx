/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { ExpandToggle } from "./ExpandToggle";

/**
 * Tests
 */

describe("ExpandToggle", () => {
  it("reports its state and calls onToggle on a click", () => {
    const onToggle = vi.fn();
    render(<ExpandToggle expanded={false} label="Expand: PLATFORM" onToggle={onToggle} />);

    const toggle = screen.getByRole("button", { name: "Expand: PLATFORM" });
    fireEvent.click(toggle);

    expect(toggle).toHaveAttribute("aria-expanded", "false");
    expect(onToggle).toHaveBeenCalledOnce();
  });

  it("reports an open row as expanded", () => {
    render(<ExpandToggle expanded label="Collapse: PLATFORM" onToggle={vi.fn()} />);

    expect(screen.getByRole("button", { name: "Collapse: PLATFORM" })).toHaveAttribute("aria-expanded", "true");
  });
});
