/**
 * Imports
 */

import { enumTranslationKeys, useTranslation } from "@neckar-hub/typescript-react-i18n";
import { Select, SelectItem, type SelectProps } from "../select";

/**
 * Prop Types
 */

interface SelectFromEnumProps<T extends Record<string, string | number>> extends Omit<SelectProps, "children"> {
  enumObject: T;
  /**
   * Name of the enum the options come from, e.g. `"MonitoringSystem"`.
   *
   * Qualifies the translation lookup — see {@link enumTranslationKeys}. Without it the lookup
   * reads the flat `enums.<value>` alone.
   */
  enumName?: string;
  /**
   * Values the user may pick; every other value of `enumObject` renders disabled. Unset, every value is selectable.
   */
  selectableValues?: readonly (string | number)[];
}

/**
 * Select dropdown that generates its options automatically from a TypeScript enum, with i18n labels.
 */

export function SelectFromEnum<T extends Readonly<Record<string, string | number>>>({
  enumObject,
  enumName,
  selectableValues,
  ...rest
}: SelectFromEnumProps<T>): React.ReactElement {
  const { t } = useTranslation();

  return (
    <Select data-slot="select-from-enum" {...rest}>
      {Object.values(enumObject).map((value) => (
        <SelectItem key={value} value={value.toString()} disabled={selectableValues !== undefined && !selectableValues.includes(value)}>
          {t(enumTranslationKeys(value, enumName))}
        </SelectItem>
      ))}
    </Select>
  );
}
