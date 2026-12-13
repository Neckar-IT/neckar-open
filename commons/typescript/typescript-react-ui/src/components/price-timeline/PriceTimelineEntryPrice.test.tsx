import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { PriceTimelineEntryPrice } from "./PriceTimelineEntryPrice";

describe("PriceTimelineEntryPrice", () => {
  it("renders a price of 1999 cents as 19.99 euros", () => {
    render(<PriceTimelineEntryPrice priceTimelineEntry={{ price: 1999, validFrom: "2020-01-01T00:00:00Z" }} />);

    expect(screen.getByText(/19[.,]99/)).toBeInTheDocument();
  });
});
