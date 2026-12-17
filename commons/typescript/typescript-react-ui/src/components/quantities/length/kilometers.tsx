import { type ZodObject } from "zod";
import { NumberOutput, type NumberOutputProps } from "../../data-display/number-output";
import { NumberInputFormField, type NumberInputFormFieldProps } from "../../forms/number-input-form-field/NumberInputFormField";
import { NumberInput, type NumberInputProps } from "../../inputs/number-input";
import { conversionFactors } from "../conversionFactors";
import { type StripUnitProps } from "../StripUnitProps";

const unit = "km";
const conversionFactor = conversionFactors.length.toKilometers;

/**
 * Displays a length in Kilometers
 *
 * @prop value - the length in meters
 */
export function KilometerOutput(props: StripUnitProps<NumberOutputProps>): React.ReactElement {
  return <NumberOutput data-slot="kilometer-output" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Component to input a length in Kilometers
 *
 * @prop value - the length in meters
 * @prop onChange - callback when the value changes
 */
export function KilometerInput(props: StripUnitProps<NumberInputProps>): React.ReactElement {
  return <NumberInput data-slot="kilometer-input" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Form Field to input a length in Kilometers
 */
export function KilometerInputFormField<T extends ZodObject>(props: StripUnitProps<NumberInputFormFieldProps<T>>): React.ReactElement {
  return <NumberInputFormField data-slot="kilometer-input-form-field" {...props} unit={unit} conversionFactor={conversionFactor} />;
}
