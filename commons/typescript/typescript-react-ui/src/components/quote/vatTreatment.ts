import type { VatTreatment } from "@neckar-hub/typescript-utils/openapi-types";

/** The rate of [vatTreatment]: the stated rate of `S`, `L` and `M`, 0 for every other category code of EN 16931. */
export function vatRateOf(vatTreatment: VatTreatment): number {
  return "rate" in vatTreatment ? vatTreatment.rate : 0;
}

/** Unique among the VAT treatments of one quote: `S` occurs once per rate. */
export function vatTreatmentKey(vatTreatment: VatTreatment): string {
  return `${vatTreatment.type}-${vatRateOf(vatTreatment)}`;
}
