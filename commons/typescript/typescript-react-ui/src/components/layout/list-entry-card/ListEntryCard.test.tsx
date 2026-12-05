import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { ListEntryCard } from "./ListEntryCard";

describe("ListEntryCard", () => {
  it("frames a read-only entry without a hover effect", () => {
    render(<ListEntryCard>Jane Doe</ListEntryCard>);

    expect(screen.getByText("Jane Doe")).toHaveClass("flex flex-col gap-1 rounded-md border p-4", { exact: true });
  });

  it("tints a linked entry on hover and keeps every text of the link without underline", () => {
    render(
      <ListEntryCard asChild={true}>
        <a href="/tenders/1">Rahmenvertrag Softwareentwicklung</a>
      </ListEntryCard>,
    );

    expect(screen.getByRole("link", { name: "Rahmenvertrag Softwareentwicklung" })).toHaveClass(
      "flex flex-col gap-1 rounded-md border p-4 hover:bg-muted/50 hover:no-underline hover:**:no-underline",
      { exact: true },
    );
  });
});
