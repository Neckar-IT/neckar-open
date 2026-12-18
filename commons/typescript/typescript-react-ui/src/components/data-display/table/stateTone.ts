/**
 * The state of a table row; every value except `neutral` marks the row in the color of its `--state-*` token.
 */
export type StateTone = "neutral" | "success" | "warning" | "error" | "critical" | "unknown";
