/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { DescriptionList, DescriptionListItem } from "./DescriptionList";

/**
 * Tests
 */

describe("DescriptionListItem", () => {
  it("shows the label with its action and the value", () => {
    render(
      <DescriptionList>
        <DescriptionListItem action={<button type="button">Add a label</button>} label="Labels">
          ci
        </DescriptionListItem>
      </DescriptionList>,
    );

    expect(screen.getByRole("term")).toHaveTextContent("LabelsAdd a label");
    expect(screen.getByRole("definition")).toHaveTextContent("ci");
  });

  it("spaces its rows closer and sets the values in normal weight in a compact list", () => {
    render(
      <DescriptionList density="compact">
        <DescriptionListItem label="Key">OBJ-12</DescriptionListItem>
      </DescriptionList>,
    );

    expect(screen.getByRole("definition")).toHaveClass("font-normal");
    expect(screen.getByRole("definition").parentElement).toHaveClass("py-2");
  });

  it("keeps the spacing and weight of a details page by default", () => {
    render(
      <DescriptionList>
        <DescriptionListItem label="Key">OBJ-12</DescriptionListItem>
      </DescriptionList>,
    );

    expect(screen.getByRole("definition")).toHaveClass("font-medium");
    expect(screen.getByRole("definition").parentElement).toHaveClass("py-3");
  });
});
