import { render, screen } from "@testing-library/react";
import type { ReactElement } from "react";
import { FormattedDateTime } from "./formatted-date-time";
import { RESPONSIVE_TABLE_CARDS_SLOT } from "./responsive-table/ResponsiveTable";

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
  return renderedTextOf(<FormattedDateTime date={instant} />);
}

/** The text the element renders, in the language and time zone the test runs in: `renderedTextOf(<EuroOutput value={7823} />)`. */
export function renderedTextOf(element: ReactElement): string {
  const { container, unmount } = render(element);
  const text = container.textContent;
  unmount();
  return text;
}

/** Selects the card list of a `ResponsiveTable` or `SkeletonResponsiveTable`. */
export const RESPONSIVE_TABLE_CARDS_SELECTOR = `[data-slot="${RESPONSIVE_TABLE_CARDS_SLOT}"]`;
