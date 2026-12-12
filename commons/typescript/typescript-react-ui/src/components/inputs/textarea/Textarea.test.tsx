/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { Textarea } from "./Textarea";

/**
 * Tests
 */

describe("Textarea", () => {
  it("reports null when the text is deleted", () => {
    const onChange = vi.fn();
    render(<Textarea value="abc" onChange={onChange} />);

    fireEvent.change(screen.getByRole("textbox"), { target: { value: "" } });

    expect(onChange).toHaveBeenCalledExactlyOnceWith(null);
  });

  it("clears the text by its clear button and keeps the focus in the text", () => {
    const onChange = vi.fn();
    render(<Textarea value={"first line\nsecond line"} onChange={onChange} />);

    fireEvent.click(screen.getByRole("button", { name: "Clear" }));

    expect(onChange).toHaveBeenCalledExactlyOnceWith(null);
    expect(document.activeElement).toBe(screen.getByRole("textbox"));
  });

  it("shows no clear button while it holds no text", () => {
    render(<Textarea value={null} onChange={() => {}} />);

    expect(screen.queryByRole("button", { name: "Clear" })).toBeNull();
  });

  it("disables the clear button of a disabled textarea", () => {
    render(<Textarea disabled={true} value="abc" onChange={() => {}} />);

    expect(screen.getByRole("button", { name: "Clear" })).toBeDisabled();
  });
});
