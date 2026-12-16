import type { Options } from "nuqs";

/** Whether a change of a search parameter adds a browser history entry (`push`) or replaces the current one (`replace`). */
export type SearchParamHistory = NonNullable<Options["history"]>;
