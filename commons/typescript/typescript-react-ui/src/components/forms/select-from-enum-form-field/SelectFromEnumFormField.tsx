/**
 * Imports
 */

import { extractEnumFromFormSchema } from "@neckar-hub/typescript-utils/zod-utils";
import type { ZodObject } from "zod";
import { SelectFromEnum } from "../../inputs/select-from-enum/SelectFromEnum";
import { FormFieldBase, type FormFieldBaseProps } from "../form";

/**
 * Prop Types
 */

interface SelectFromEnumFormFieldProps<T extends ZodObject> extends FormFieldBaseProps<T> {
  placeholder?: string;
  /**
   * Name of the enum behind this field, e.g. `"MonitoringSystem"` — qualifies the label lookup.
   * See {@link SelectFromEnum}.
   */
  enumName?: string;
  /**
   * See {@link SelectFromEnum}.
   */
  selectableValues?: readonly (string | number)[];
}

/**
 * Select Form Field explicitly for Enums
 */

export function SelectFromEnumFormField<T extends ZodObject>({
  enumName,
  selectableValues,
  ...rest
}: SelectFromEnumFormFieldProps<T>): React.ReactElement {
  const extractedEnum = extractEnumFromFormSchema(rest.formSchema, rest.fieldName);

  return (
    <FormFieldBase
      data-slot="select-from-enum-form-field"
      {...rest}
      render={({ field, fieldState }) => (
        <SelectFromEnum
          {...field}
          isInvalid={fieldState.invalid}
          enumObject={extractedEnum}
          enumName={enumName}
          selectableValues={selectableValues}
        />
      )}
    />
  );
}
