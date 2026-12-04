import type { VatCategory } from "@neckar-hub/typescript-utils/openapi-types";

/** The rate of [vatCategory]: the stated rate of `S`, `L` and `M`, 0 for every other category of EN 16931. */
export function vatRateOf(vatCategory: VatCategory): number {
  return "rate" in vatCategory ? vatCategory.rate : 0;
}

/** Unique among the categories of one quote: `S` occurs once per rate. */
export function vatCategoryKey(vatCategory: VatCategory): string {
  return `${vatCategory.type}-${vatRateOf(vatCategory)}`;
}
