import type { UseFormReturn } from "react-hook-form";
import { ArticleConditionsPriceOverview } from "./ArticleConditionsPriceOverview";
import type { ArticleConditionsTimelineEntryUpsertRequestSchema } from "./useArticleConditionsTimelineEntryFormResolver";
import {
  type FetchArticleConditionsPriceSummary,
  useConnectArticleConditionsPriceSummaryCompanion,
} from "./useConnectArticleConditionsPriceSummaryCompanion";

interface ArticleConditionsPriceOverviewSectionProps {
  form: UseFormReturn<ArticleConditionsTimelineEntryUpsertRequestSchema>;
  /** The product's generated `calculateArticleConditionsPriceSummary`. */
  fetchPriceSummary: FetchArticleConditionsPriceSummary;
  className?: string;
  "data-slot"?: string;
  /**
   * The first query-key segment: the collection of the endpoint `fetchPriceSummary` calls, the path segment
   * below `api/` (`"books"` for `/api/books/conditions-timeline/companion/price-summary`).
   */
  endpointCollection: string;
}

/**
 * The price overview bound to its form — a page mounts it as the last child of its form content.
 */
export function ArticleConditionsPriceOverviewSection({
  form,
  fetchPriceSummary,
  endpointCollection,
  className,
  "data-slot": dataSlot = "article-conditions-price-overview-section",
}: ArticleConditionsPriceOverviewSectionProps): React.ReactElement {
  return (
    <ArticleConditionsPriceOverview
      data-slot={dataSlot}
      className={className}
      summary={useConnectArticleConditionsPriceSummaryCompanion(form, fetchPriceSummary, endpointCollection)}
    />
  );
}
