/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { AddEntryButton } from "./AddEntryButton";

/**
 * Tests
 */

describe("AddEntryButton", () => {
  it("names the list it adds to and calls onAdd on a click", () => {
    const onAdd = vi.fn();
    render(<AddEntryButton label="Add a label" onAdd={onAdd} />);

    fireEvent.click(screen.getByRole("button", { name: "Add a label" }));

    expect(onAdd).toHaveBeenCalledOnce();
  });

  it("calls nothing while disabled", () => {
    const onAdd = vi.fn();
    render(<AddEntryButton disabled label="Add a label" onAdd={onAdd} />);

    fireEvent.click(screen.getByRole("button", { name: "Add a label" }));

    expect(onAdd).not.toHaveBeenCalled();
  });
});
