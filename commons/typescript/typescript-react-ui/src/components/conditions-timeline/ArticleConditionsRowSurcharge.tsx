import type { ArticleConditionsPriceRow } from "@neckar-hub/typescript-utils/openapi-types";
import { NoValue } from "../text/no-value";
import { SurchargeOutput } from "./PriceSurcharge";

/** The server-calculated surcharge of a part or accessory row. */
export function ArticleConditionsRowSurcharge({
  row,
  className,
  "data-slot": dataSlot = "article-conditions-row-surcharge",
}: {
  row: ArticleConditionsPriceRow;
  className?: string;
  "data-slot"?: string;
}): React.ReactElement {
  return row.surcharge === null ? (
    <NoValue data-slot={dataSlot} className={className} />
  ) : (
    <SurchargeOutput data-slot={dataSlot} className={className} surcharge={row.surcharge} surchargeRate={row.surchargeRate} />
  );
}
