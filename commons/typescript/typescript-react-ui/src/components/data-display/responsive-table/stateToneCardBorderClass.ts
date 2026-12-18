import type { StateTone } from "../table";

/**
 * Left border of a card of `ResponsiveTable`; `neutral` keeps the border width, so every card has the same inset.
 * The color sets the left side alone, so the `divide-y` line between two cards keeps the `border` color.
 */
export const stateToneCardBorderClass: Readonly<Record<StateTone, string>> = {
  neutral: "border-l-4 border-l-transparent",
  success: "border-l-4 border-l-state-success",
  warning: "border-l-4 border-l-state-warning",
  error: "border-l-4 border-l-state-error",
  critical: "border-l-4 border-l-state-critical",
  unknown: "border-l-4 border-l-state-unknown",
};
