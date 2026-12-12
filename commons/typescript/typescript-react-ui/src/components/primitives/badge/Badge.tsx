/**
 * Imports
 */

import { Badge as ShadcnBadge, badgeVariants } from "@neckar-hub/typescript-react-ui-primitives/ui/badge";
import { cn } from "cn";

/**
 * Prop Types
 */

export type BadgeProps = React.ComponentProps<typeof ShadcnBadge> & {
  /** `sm` is the compact tag beside a title in a dense list, such as a label or the kind of a reference. */
  size?: "default" | "sm";
};

/**
 * Small inline label used to highlight status, counts, or categories with color variants.
 */

export function Badge({ size = "default", className, ...rest }: BadgeProps): React.ReactElement {
  return <ShadcnBadge className={cn({ "h-4 rounded px-1 text-[10px]": size === "sm" }, className)} {...rest} />;
}

export { badgeVariants };
