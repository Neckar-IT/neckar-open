import { render } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { TwoLineCell } from "./TwoLineCell";

describe("TwoLineCell", () => {
  it("renders both lines in their slots", () => {
    const { container } = render(
      <TwoLineCell primary="typescript-react-ui" secondary="internal/open/commons/typescript/typescript-react-ui" />,
    );

    expect(container.querySelector('[data-slot="two-line-cell"]')).not.toBeNull();
    expect(container.querySelector('[data-slot="two-line-cell-primary"]')?.textContent).toBe("typescript-react-ui");
    expect(container.querySelector('[data-slot="two-line-cell-secondary"]')?.textContent).toBe(
      "internal/open/commons/typescript/typescript-react-ui",
    );
  });

  it("lets the className of the caller win a conflict", () => {
    const { container } = render(<TwoLineCell primary="typescript-react-ui" className="justify-start" />);

    const root = container.querySelector('[data-slot="two-line-cell"]');
    expect(root?.className).toContain("justify-start");
    expect(root?.className).not.toContain("justify-center");
  });

  it("sets the weight of the second line instead of inheriting the bold card header", () => {
    const { container } = render(<TwoLineCell primary="typescript-react-ui" secondary="internal/open/commons" />);

    expect(container.querySelector('[data-slot="two-line-cell-secondary"]')?.className).toContain("font-normal");
  });

  it.each([false, null, undefined])("renders no second line for %s", (secondary) => {
    const { container } = render(<TwoLineCell primary="typescript-react-ui" secondary={secondary} />);

    expect(container.querySelector('[data-slot="two-line-cell-secondary"]')).toBeNull();
  });
});
