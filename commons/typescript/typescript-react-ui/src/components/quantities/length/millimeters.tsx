import { type ZodObject } from "zod";
import { NumberOutput, type NumberOutputProps } from "../../data-display/number-output";
import { NumberInputFormField, type NumberInputFormFieldProps } from "../../forms/number-input-form-field/NumberInputFormField";
import { NumberInput, type NumberInputProps } from "../../inputs/number-input";
import { conversionFactors } from "../conversionFactors";
import { type StripUnitProps } from "../StripUnitProps";

const unit = "mm";
const conversionFactor = conversionFactors.length.toMillimeters;

/**
 * Displays a length in Millimeters
 *
 * @prop value - the length in meters
 */
export function MillimeterOutput(props: StripUnitProps<NumberOutputProps>): React.ReactElement {
  return <NumberOutput data-slot="millimeter-output" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Component to input a length in Millimeters
 *
 * @prop value - the length in meters
 * @prop onChange - callback when the value changes
 */
export function MillimeterInput(props: StripUnitProps<NumberInputProps>): React.ReactElement {
  return <NumberInput data-slot="millimeter-input" {...props} unit={unit} conversionFactor={conversionFactor} />;
}

/**
 * Form Field to input a length in Millimeters
 */
export function MillimeterInputFormField<T extends ZodObject>(props: StripUnitProps<NumberInputFormFieldProps<T>>): React.ReactElement {
  return <NumberInputFormField data-slot="millimeter-input-form-field" {...props} unit={unit} conversionFactor={conversionFactor} />;
}
