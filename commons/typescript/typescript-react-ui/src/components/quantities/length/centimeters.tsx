import { type ZodObject } from "zod";
import { NumberOutput, type NumberOutputProps } from "../../data-display/number-output";
import { NumberInputFormField, type NumberInputFormFieldProps } from "../../forms/number-input-form-field/NumberInputFormField";
import { NumberInput, type NumberInputProps } from "../../inputs/number-input";
import { conversionFactors } from "../conversionFactors";
import { type StripUnitProps } from "../StripUnitProps";

const unit = "cm";
const conversionFactor = conversionFactors.length.toCentimeters;

/**
 * Displays a length in Centimeters
 *
 * @prop value - the length in meters
 */
export function CentimeterOutput(props: StripUnitProps<NumberOutputProps>): React.ReactElement {
  return <NumberOutput data-slot="centimeter-output" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Component to input a length in Centimeters
 *
 * @prop value - the length in meters
 * @prop onChange - callback when the value changes
 */
export function CentimeterInput(props: StripUnitProps<NumberInputProps>): React.ReactElement {
  return <NumberInput data-slot="centimeter-input" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Form Field to input a length in Centimeters
 */
export function CentimeterInputFormField<T extends ZodObject>(props: StripUnitProps<NumberInputFormFieldProps<T>>): React.ReactElement {
  return <NumberInputFormField data-slot="centimeter-input-form-field" {...props} unit={unit} conversionFactor={conversionFactor} />;
}
