/**
 * Imports
 */

import { capitalizeFirstCharacter } from "@neckar-hub/typescript-utils/converters";
import { parseAsString, useQueryState } from "nuqs";
import type { SearchParamHistory } from "./searchParamHistory";

/**
 * Hook to manage a single string search parameter.
 * This hook should not be used for filters (i.e. in tables or lists), use the `useStringFilterSearchParam` hook instead.
 *
 * @param key - The key of the search parameter
 * @param prefix - Optional prefix for the URL keys
 * @param history - `push` (default) adds a browser history entry per change, `replace` replaces the current one
 */

export function useStringSearchParam(key: string, prefix?: string, history: SearchParamHistory = "push") {
  const parsedKey = prefix ? `${prefix}${capitalizeFirstCharacter(key)}` : key;
  const [param, setParam] = useQueryState(parsedKey, parseAsString.withOptions({ history }));

  const value: string | undefined = param ?? undefined;

  const setValue = (value: string | undefined) => {
    void setParam(value ?? null);
  };

  return [value, setValue] as const;
}
