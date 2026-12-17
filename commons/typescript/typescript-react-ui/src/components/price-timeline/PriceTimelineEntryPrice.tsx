import type { PriceTimelineEntryView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { EuroOutput } from "../quantities/money/euros";

export const PriceTimelineEntryPrice = entityPropertyRenderer("priceTimelineEntry")<PriceTimelineEntryView>({
  displayName: "PriceTimelineEntryPrice",
  dataSlot: "price-timeline-entry-price",
  render: ({ entity }) => <EuroOutput value={entity.price} />,
});
