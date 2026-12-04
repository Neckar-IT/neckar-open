import type { TFunction } from "i18next";

/**
 * The label of a role: `admin` reads `RoleLabel.admin`; a role without a translation shows its `roleLabel`.
 * A `roleLabel` is free text, so i18next neither interpolates nor nests it.
 */
export function roleLabelText(t: TFunction<"translation">, roleLabel: string): string {
  return t(`RoleLabel.${roleLabel}`, { defaultValue: roleLabel, skipInterpolation: true });
}
