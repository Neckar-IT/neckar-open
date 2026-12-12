/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { InlineTextEdit } from "./InlineTextEdit";

/**
 * Tests
 */

describe("InlineTextEdit", () => {
  it("edits a one-line value on a click and saves the trimmed text on Enter", async () => {
    const onSave = vi.fn();
    render(<InlineTextEdit display="old" label="Goal" onSave={onSave} singleLine={true} text="old" />);

    await userEvent.click(screen.getByRole("button", { name: "Edit Goal" }));
    await userEvent.clear(screen.getByRole("textbox", { name: "Goal" }));
    await userEvent.keyboard(" new {Enter}");

    expect(onSave).toHaveBeenCalledExactlyOnceWith("new");
    expect(screen.queryByRole("textbox")).toBeNull();
  });

  it("saves a multi-line value on Ctrl+Enter and keeps Enter for a new line", async () => {
    const onSave = vi.fn();
    render(<InlineTextEdit display="-" label="Note" onSave={onSave} text={null} />);

    await userEvent.click(screen.getByRole("button", { name: "Edit Note" }));
    await userEvent.keyboard("first{Enter}second{Control>}{Enter}{/Control}");

    expect(onSave).toHaveBeenCalledExactlyOnceWith("first\nsecond");
  });

  it("discards the draft on Escape", async () => {
    const onSave = vi.fn();
    render(<InlineTextEdit display="old" label="Goal" onSave={onSave} singleLine={true} text="old" />);

    await userEvent.click(screen.getByRole("button", { name: "Edit Goal" }));
    await userEvent.keyboard("changed{Escape}");

    expect(onSave).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Edit Goal" })).toHaveTextContent("old");
  });

  it("names the problem of an invalid draft on Enter and saves nothing", async () => {
    const onSave = vi.fn();
    render(
      <InlineTextEdit
        display="old"
        label="Goal"
        onSave={onSave}
        problemOf={(text) => (text === null ? "Enter a goal." : null)}
        singleLine={true}
        text="old"
      />,
    );

    await userEvent.click(screen.getByRole("button", { name: "Edit Goal" }));
    await userEvent.clear(screen.getByRole("textbox", { name: "Goal" }));
    await userEvent.keyboard("{Enter}");

    expect(screen.getByText("Enter a goal.")).toBeInTheDocument();
    expect(onSave).not.toHaveBeenCalled();
  });

  it("starts no edit while disabled", () => {
    render(<InlineTextEdit disabled={true} display="old" label="Goal" onSave={() => {}} text="old" />);

    expect(screen.getByRole("button", { name: "Edit Goal" })).toBeDisabled();
  });
});
