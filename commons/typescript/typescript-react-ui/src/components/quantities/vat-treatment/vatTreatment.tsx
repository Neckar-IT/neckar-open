/**
 * Components to select and display a VAT treatment.
 *
 * A VAT treatment is the wire shape of the Kotlin sealed interface `it.neckar.financial.currency.VatTreatment`:
 * the category code of UNTDID 5305 under `type`, and the rate as a fraction (0.19 is 19 %) for the codes that carry one.
 *
 * The select offers the treatments of a German business: 19 %, 7 %, zero rated, exempt and reverse charge.
 */

import { useNumberFormatter } from "@neckar-hub/typescript-react-i18n";
import { isNotDefined } from "@neckar-hub/typescript-utils/lang";
import { cn } from "cn";
import type { ReactElement } from "react";
import type { ZodObject } from "zod";
import { FormFieldBase, type FormFieldBaseProps } from "../../forms/form";
import { SelectFromList } from "../../inputs/select-from-list";
import { NoValue } from "../../text/no-value";
import { conversionFactors } from "../conversionFactors";

/**
 * A VAT treatment as it crosses the wire: `{ type: "S", rate: 0.19 }` or `{ type: "Z" }`; a code without a rate of its own carries only the code.
 */
export type VatTreatmentValue = { type: "S" | "L" | "M"; rate: number } | { type: "Z" | "E" | "AE" | "K" | "G" | "O" };

/**
 * The treatments the select offers, in the order a German business uses them.
 */
export const vatTreatmentOptions: VatTreatmentValue[] = [
  { type: "S", rate: 0.19 },
  { type: "S", rate: 0.07 },
  { type: "Z" },
  { type: "E" },
  { type: "AE" },
];

/**
 * The rate of a treatment as a fraction; zero for every category code without a rate of its own.
 */
export function vatTreatmentRate(treatment: VatTreatmentValue): number {
  return "rate" in treatment ? treatment.rate : 0;
}

/**
 * Formats a treatment as its rate in percent ("19 %"), followed by the category code for every code but S ("0 % (Z)").
 */
function useVatTreatmentFormatter(): (treatment: VatTreatmentValue) => string {
  const formatNumber = useNumberFormatter(0);
  return (treatment) => {
    const percentage = `${formatNumber(vatTreatmentRate(treatment) * conversionFactors.fraction.toPercent)} %`;
    return treatment.type === "S" ? percentage : `${percentage} (${treatment.type})`;
  };
}

export interface VatTreatmentOutputProps extends Omit<React.ComponentProps<"span">, "children"> {
  value: VatTreatmentValue | null | undefined;
}

/**
 * Displays a VAT treatment as its rate in percent ("19 %"); a category code other than S stands beside it ("0 % (Z)").
 */
export function VatTreatmentOutput({ value, className, ...rest }: VatTreatmentOutputProps): ReactElement {
  const formatVatTreatment = useVatTreatmentFormatter();

  return (
    <span data-slot="vat-treatment-output" {...rest} className={cn("text-nowrap whitespace-nowrap", className)}>
      {isNotDefined(value) ? <NoValue /> : formatVatTreatment(value)}
    </span>
  );
}

interface SelectVatTreatmentProps {
  className?: string;
  "data-slot"?: string;
  value?: VatTreatmentValue | null;
  onChange?: (value: VatTreatmentValue | null) => void;
  placeholder?: string;
  isInvalid?: boolean;
}

/**
 * Component to select a VAT treatment out of [vatTreatmentOptions], labelled the way [VatTreatmentOutput] shows it.
 */
export function SelectVatTreatment({
  value,
  onChange,
  placeholder,
  isInvalid,
  className,
  "data-slot": dataSlot = "select-vat-treatment",
}: SelectVatTreatmentProps): ReactElement {
  const formatVatTreatment = useVatTreatmentFormatter();

  return (
    <SelectFromList
      data-slot={dataSlot}
      options={vatTreatmentOptions}
      itemRenderer={formatVatTreatment}
      value={value}
      onChange={(newValue) => onChange?.(newValue)}
      placeholder={placeholder}
      isInvalid={isInvalid}
      className={className}
    />
  );
}

export type SelectVatTreatmentFormFieldProps<T extends ZodObject> = FormFieldBaseProps<T> & {
  placeholder?: string;
};

/**
 * Form field to select a VAT treatment. The form value is the wire shape of `it.neckar.financial.currency.VatTreatment`.
 */
export function SelectVatTreatmentFormField<T extends ZodObject>({
  placeholder,
  ...rest
}: SelectVatTreatmentFormFieldProps<T>): ReactElement {
  return (
    <FormFieldBase
      data-slot="select-vat-treatment-form-field"
      {...rest}
      render={({ field, fieldState }) => {
        return <SelectVatTreatment {...field} placeholder={placeholder} isInvalid={fieldState.invalid} />;
      }}
    />
  );
}
