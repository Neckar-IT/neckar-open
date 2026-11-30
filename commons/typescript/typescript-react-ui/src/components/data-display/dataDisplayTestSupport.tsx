import { render, screen } from "@testing-library/react";
import { FormattedDateTime } from "./formatted-date-time";

/** The value element `EntityDetailsList` renders behind the label; throws for a label without a value element. */
export function detailsValueElementOf(label: string): HTMLElement {
  const valueElement = screen.getByText(label).nextElementSibling;
  if (valueElement instanceof HTMLElement) {
    return valueElement;
  }
  throw new Error(`No value element behind the label ${label}`);
}

/** The text of the value `EntityDetailsList` renders behind the label; throws for a label without a value element. */
export function detailsValueOf(label: string): string {
  return detailsValueElementOf(label).textContent;
}

/** The text `FormattedDateTime` renders for the instant, in the language and time zone the test runs in. */
export function formattedDateTimeOf(instant: string): string {
  const { container, unmount } = render(<FormattedDateTime date={instant} />);
  const text = container.textContent;
  unmount();
  return text;
}
