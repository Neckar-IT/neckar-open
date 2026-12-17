import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { MetaRow } from "./MetaRow";

describe("MetaRow", () => {
  it("lets the className of the caller replace the default gap", () => {
    render(<MetaRow className="gap-x-5">Draft</MetaRow>);

    const row = screen.getByText("Draft");
    expect(row).toHaveClass("gap-x-5");
    expect(row).not.toHaveClass("gap-x-3");
    expect(row).toHaveAttribute("data-slot", "meta-row");
  });
});
