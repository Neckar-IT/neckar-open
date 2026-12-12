import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ResizableGroup, ResizableHandle, ResizablePanel } from "./Resizable";

const GroupWidthPx = 1000;

function Layout() {
  return (
    <ResizableGroup id="test-layout" orientation="horizontal">
      <ResizablePanel defaultSize="30" id="tree" minSize="20">
        tree
      </ResizablePanel>
      <ResizableHandle label="Resize the tree" />
      <ResizablePanel id="main" minSize="20">
        main
      </ResizablePanel>
    </ResizableGroup>
  );
}

function separatorValue(): number {
  return Number(screen.getByRole("separator", { name: "Resize the tree" }).getAttribute("aria-valuenow"));
}

describe("ResizableGroup", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.spyOn(HTMLElement.prototype, "offsetWidth", "get").mockReturnValue(GroupWidthPx);
    vi.spyOn(HTMLElement.prototype, "offsetHeight", "get").mockReturnValue(600);
    vi.spyOn(HTMLElement.prototype, "getBoundingClientRect").mockReturnValue(DOMRect.fromRect({ width: GroupWidthPx, height: 600 }));
  });

  it("starts at the default size and resizes with the arrow keys of the focused separator", async () => {
    render(<Layout />);
    expect(separatorValue()).toBe(30);
    screen.getByRole("separator", { name: "Resize the tree" }).focus();
    await userEvent.keyboard("{ArrowRight}");
    expect(separatorValue()).toBeGreaterThan(30);
  });

  it("restores the sizes of the last visit from localStorage", async () => {
    const first = render(<Layout />);
    screen.getByRole("separator", { name: "Resize the tree" }).focus();
    await userEvent.keyboard("{End}");
    const resized = separatorValue();
    expect(resized).toBe(80);
    first.unmount();
    render(<Layout />);
    expect(separatorValue()).toBe(resized);
  });

  it("restores the default size on a double click of the separator", async () => {
    render(<Layout />);
    const separator = screen.getByRole("separator", { name: "Resize the tree" });
    separator.focus();
    await userEvent.keyboard("{End}");
    expect(separatorValue()).toBe(80);
    fireEvent.doubleClick(separator);
    expect(separatorValue()).toBe(30);
  });
});
