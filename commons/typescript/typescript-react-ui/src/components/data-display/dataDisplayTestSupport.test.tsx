/**
 * Imports
 */

import { render, within } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { detailsValueElementOf, detailsValueOf, formattedDateTimeOf } from "./dataDisplayTestSupport";
import { EntityDetailsList } from "./entity-details-list";
import { FormattedDateTime } from "./formatted-date-time";

/**
 * Tests
 */

describe("detailsValueOf", () => {
  it("returns the value of the row the label names", () => {
    render(
      <EntityDetailsList
        rows={[
          { label: "Title", value: "Pride and Prejudice" },
          { label: "Author", value: "Jane Austen" },
        ]}
      />,
    );

    expect(detailsValueOf("Author")).toBe("Jane Austen");
  });

  it("throws for a label without a value element", () => {
    render(<span>Title</span>);

    expect(() => detailsValueOf("Title")).toThrow("No value element behind the label Title");
  });
});

describe("detailsValueElementOf", () => {
  it("returns the value element of the row the label names", () => {
    render(
      <EntityDetailsList
        rows={[
          { label: "Title", value: <a href="/books/1">Pride and Prejudice</a> },
          { label: "Author", value: <a href="/authors/1">Jane Austen</a> },
        ]}
      />,
    );

    expect(within(detailsValueElementOf("Author")).getByRole("link")).toHaveAttribute("href", "/authors/1");
  });

  it("throws for a label without a value element", () => {
    render(<span>Title</span>);

    expect(() => detailsValueElementOf("Title")).toThrow("No value element behind the label Title");
  });
});

describe("formattedDateTimeOf", () => {
  it("returns the text FormattedDateTime renders and unmounts it", () => {
    const text = formattedDateTimeOf("2026-04-01T08:30:00Z");

    expect(document.body.textContent).toBe("");
    const { container } = render(<FormattedDateTime date="2026-04-01T08:30:00Z" />);
    expect(text).toBe(container.textContent);
  });
});
