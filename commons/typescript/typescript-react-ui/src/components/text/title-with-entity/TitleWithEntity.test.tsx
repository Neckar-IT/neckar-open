import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { TitleWithEntity } from "./TitleWithEntity";

describe("TitleWithEntity", () => {
  it("renders phrasing content only, valid inside a heading", () => {
    render(
      <h2>
        <TitleWithEntity label="Archive">
          <span>Der Process</span>
        </TitleWithEntity>
      </h2>,
    );

    const heading = screen.getByRole("heading");
    expect(heading).toHaveTextContent("ArchiveDer Process");
    expect(Array.from(heading.querySelectorAll("*"), (element) => element.tagName)).toEqual(["SPAN", "SPAN", "SPAN"]);
  });
});
