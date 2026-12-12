/**
 * Imports
 */

import { fireEvent, render, screen } from "@test/test-utils";
import { describe, expect, it, vi } from "vitest";
import { DeleteButton } from "./DeleteButton";

/**
 * Tests
 */

describe("DeleteButton", () => {
  it("asks on the first click", () => {
    const onAsking = vi.fn();
    render(
      <DeleteButton asking={false} consequence="its children move up" onAsking={onAsking} onDelete={() => {}} subject="the objective" />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Delete the objective" }));

    expect(onAsking).toHaveBeenCalledExactlyOnceWith(true);
  });

  it("deletes on the second click and focuses the asking button", () => {
    const onDelete = vi.fn();
    render(
      <DeleteButton asking={true} consequence="its children move up" onAsking={() => {}} onDelete={onDelete} subject="the objective" />,
    );

    const asking = screen.getByRole("button", { name: "Delete?" });
    expect(document.activeElement).toBe(asking);
    fireEvent.click(asking);

    expect(onDelete).toHaveBeenCalledOnce();
  });
});
