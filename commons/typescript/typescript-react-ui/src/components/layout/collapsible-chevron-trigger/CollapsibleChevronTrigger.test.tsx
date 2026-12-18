import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { Collapsible, CollapsibleContent } from "../../primitives/collapsible";
import { CollapsibleChevronTrigger } from "./CollapsibleChevronTrigger";

describe("CollapsibleChevronTrigger", () => {
  it("shows a chevron in front of its label and opens the content on click", async () => {
    render(
      <Collapsible>
        <CollapsibleChevronTrigger>3 findings</CollapsibleChevronTrigger>
        <CollapsibleContent>Missing cover</CollapsibleContent>
      </Collapsible>,
    );

    const trigger = screen.getByRole("button", { name: "3 findings" });
    expect(trigger).toHaveAttribute("data-state", "closed");
    expect(trigger).toHaveAttribute("data-slot", "collapsible-chevron-trigger");
    expect(trigger.firstElementChild?.tagName).toBe("svg");
    expect(screen.queryByText("Missing cover")).not.toBeInTheDocument();

    await userEvent.click(trigger);

    expect(trigger).toHaveAttribute("data-state", "open");
    expect(screen.getByText("Missing cover")).toBeVisible();
  });
});
