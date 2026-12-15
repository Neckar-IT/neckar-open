/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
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
    expect(screen.queryByRole("textbox")).toBeNull();
    expect(screen.getByText("old")).toBeInTheDocument();
  });

  it("starts the edit on a click on the shown value", async () => {
    render(<InlineTextEdit display="old" label="Goal" onSave={() => {}} singleLine={true} text="old" />);

    await userEvent.click(screen.getByText("old"));

    expect(screen.getByRole("textbox", { name: "Goal" })).toHaveValue("old");
  });

  it("keeps a text selection in the shown value", () => {
    render(<InlineTextEdit display="old value" label="Goal" onSave={() => {}} singleLine={true} text="old value" />);

    const shown = screen.getByText("old value");
    window.getSelection()?.selectAllChildren(shown);
    try {
      // The click that ends a drag selection; userEvent would collapse the selection on its own mousedown.
      fireEvent.click(shown);

      expect(screen.queryByRole("textbox")).toBeNull();
    } finally {
      window.getSelection()?.removeAllRanges();
    }
  });

  it("starts the edit while text outside the shown value is selected", () => {
    render(
      <>
        <p>elsewhere</p>
        <InlineTextEdit display="old" label="Goal" onSave={() => {}} singleLine={true} text="old" />
      </>,
    );

    window.getSelection()?.selectAllChildren(screen.getByText("elsewhere"));
    try {
      fireEvent.click(screen.getByText("old"));

      expect(screen.getByRole("textbox", { name: "Goal" })).toBeInTheDocument();
    } finally {
      window.getSelection()?.removeAllRanges();
    }
  });

  it("keeps a link in the shown value a link, outside the edit button", async () => {
    render(
      <InlineTextEdit
        display={
          <a href="#target" onClick={(event) => event.preventDefault()}>
            target
          </a>
        }
        label="Details"
        onSave={() => {}}
        text="[target](#target)"
      />,
    );

    const link = screen.getByRole("link", { name: "target" });
    expect(screen.getByRole("button", { name: "Edit Details" })).not.toContainElement(link);
    await userEvent.click(link);

    expect(screen.queryByRole("textbox")).toBeNull();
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

  it("starts no edit while disabled", async () => {
    render(<InlineTextEdit disabled={true} display="old" label="Goal" onSave={() => {}} text="old" />);

    expect(screen.getByRole("button", { name: "Edit Goal" })).toBeDisabled();
    await userEvent.click(screen.getByText("old"));

    expect(screen.queryByRole("textbox")).toBeNull();
  });
});
