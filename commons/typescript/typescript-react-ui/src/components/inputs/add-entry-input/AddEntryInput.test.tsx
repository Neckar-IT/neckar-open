/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AddEntryInput, matchingSuggestions } from "./AddEntryInput";
import { AddEntryPairInput } from "./AddEntryPairInput";

/**
 * Tests
 */

describe("matchingSuggestions", () => {
  it("puts the suggestions that start with the text before those that contain it, ignoring case, at most eight", () => {
    expect(matchingSuggestions(["backend", "CI", "decision", "ci-image"], "ci")).toEqual(["CI", "ci-image", "decision"]);
    expect(matchingSuggestions(["a1", "a2", "a3", "a4", "a5", "a6", "a7", "a8", "a9"], " ")).toHaveLength(8);
  });
});

describe("AddEntryInput", () => {
  it("adds the trimmed text on Enter and stays open, empty, for the next entry", async () => {
    const onSubmit = vi.fn();
    render(<AddEntryInput autoFocus={true} onSubmit={onSubmit} placeholder="New label" />);

    await userEvent.keyboard("  ci  {Enter}");

    expect(onSubmit).toHaveBeenCalledExactlyOnceWith("ci");
    expect(screen.getByRole("textbox", { name: "New label" })).toHaveValue("");
  });

  it("adds the suggestion chosen with the arrow keys", async () => {
    const onSubmit = vi.fn();
    render(<AddEntryInput autoFocus={true} onSubmit={onSubmit} placeholder="New label" suggestions={["backend", "ci"]} />);

    await userEvent.keyboard("c{ArrowDown}{Enter}");

    expect(onSubmit).toHaveBeenCalledExactlyOnceWith("ci");
  });

  it("cancels on Escape", async () => {
    const onCancel = vi.fn();
    render(<AddEntryInput autoFocus={true} onCancel={onCancel} onSubmit={() => {}} placeholder="New label" />);

    await userEvent.keyboard("{Escape}");

    expect(onCancel).toHaveBeenCalledOnce();
  });
});

describe("AddEntryPairInput", () => {
  it("adds the pair on Enter and names the problem the caller returns", async () => {
    const onSubmit = vi.fn<(first: string | null, second: string | null) => string | null>().mockReturnValueOnce("Unknown key.");
    render(<AddEntryPairInput firstLabel="Kind" onCancel={() => {}} onSubmit={onSubmit} secondLabel="Key" />);

    await userEvent.keyboard("blocks{Tab}AM-1{Enter}");

    expect(onSubmit).toHaveBeenCalledExactlyOnceWith("blocks", "AM-1");
    expect(screen.getByText("Unknown key.")).toBeInTheDocument();
  });
});
