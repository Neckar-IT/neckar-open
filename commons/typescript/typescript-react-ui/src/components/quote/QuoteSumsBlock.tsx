import { Trans } from "@neckar-hub/typescript-react-i18n";
import type { QuoteSums } from "@neckar-hub/typescript-utils/openapi-types";
import { cn } from "cn";
import { Fragment } from "react";
import { embeddedTranslationNamespace, useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { EuroOutput, VatRateOutput } from "../quantities";
import { vatTreatmentKey } from "./vatTreatment";

interface QuoteSumsBlockProps {
  sums: QuoteSums;
  className?: string;
  "data-slot"?: string;
}

/**
 * The sum block below a quote: the subtotal and the discount when there is one, then net, the tax per rate
 * with the net amount it applies to, and gross — so a reader can recalculate the gross from the block itself.
 */
export function QuoteSumsBlock({ sums, className, "data-slot": dataSlot = "quote-sums-block" }: QuoteSumsBlockProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();

  return (
    <dl
      data-slot={dataSlot}
      className={cn("ml-auto grid w-fit grid-cols-[max-content_8rem] gap-x-4 gap-y-1 text-sm [&>dd]:text-right", className)}
    >
      {sums.discount === 0 ? null : (
        <>
          <dt>{t("quote.sums.preDiscountNet")}</dt>
          <dd>
            <EuroOutput value={sums.preDiscountNet} />
          </dd>
          <dt>{t("quote.sums.discount")}</dt>
          <dd>
            <EuroOutput value={sums.discount} />
          </dd>
        </>
      )}
      <dt>{t("quote.sums.net")}</dt>
      <dd>
        <EuroOutput value={sums.net} />
      </dd>
      {sums.vatBreakdown.map((line) => (
        <Fragment key={vatTreatmentKey(line.treatment)}>
          <dt>
            <Trans
              i18nKey="quote.sums.vatOnNet"
              ns={embeddedTranslationNamespace}
              components={{
                rate: <VatRateOutput value={line.amounts.vatRate} />,
                net: <EuroOutput value={line.amounts.net} />,
              }}
            />
          </dt>
          <dd>
            <EuroOutput value={line.amounts.vatAmount} />
          </dd>
        </Fragment>
      ))}
      <dt className="font-bold">{t("quote.sums.gross")}</dt>
      <dd className="font-bold">
        <EuroOutput value={sums.gross} />
      </dd>
    </dl>
  );
}
