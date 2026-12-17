import { render } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { FormFieldDisplay } from "./FormFieldDisplay";

describe("FormFieldDisplay", () => {
  it("carries the data-slot of a wrapper on the root", () => {
    const { container } = render(<FormFieldDisplay data-slot="surcharge-preview">value</FormFieldDisplay>);
    expect(container.firstElementChild).toHaveAttribute("data-slot", "surcharge-preview");
  });
});
