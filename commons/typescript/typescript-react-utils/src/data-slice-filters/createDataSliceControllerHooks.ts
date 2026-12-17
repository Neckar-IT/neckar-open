import type { DataSliceController, DataSliceParams, FilterParams, SortCriteriaOf } from "./DataSliceController";
import type { ParamCodec, ParamDefinition } from "./paramCodecs";
import { urlValuesOf } from "./paramValues";
import { useDataSliceControllerFromState } from "./useDataSliceControllerFromState";
import { useDataSliceControllerFromUrl } from "./useDataSliceControllerFromUrl";

export interface DataSliceControllerHooks<Params extends DataSliceParams<string>> {
  useFromUrl: (prefix?: string) => DataSliceController<Params, SortCriteriaOf<Params>>;
  useFromState: () => DataSliceController<Params, SortCriteriaOf<Params>>;
  /**
   * The search params that open the table with these filter values, each encoded by the codec `useFromUrl` reads;
   * a value encoded as `null` stays out. The names carry no prefix, as `useFromUrl()` reads them.
   */
  searchParams: (values: Partial<FilterParams<Params>>) => Record<string, string>;
}

/**
 * Builds the URL controller, the state controller and the link search params of one table from one parameter
 * definition. Call it once per module, so `definition` keeps its identity across renders.
 */
export function createDataSliceControllerHooks<Params extends DataSliceParams<string>>(
  definition: ParamDefinition<Params>,
  sortCriteria: Readonly<Record<string, SortCriteriaOf<Params>>>,
): DataSliceControllerHooks<Params> {
  const codecOf = new Map(Object.entries<ParamCodec<unknown>>(definition));
  return {
    useFromUrl: (prefix) => useDataSliceControllerFromUrl<Params>(definition, sortCriteria, prefix),
    useFromState: () => useDataSliceControllerFromState<Params>(definition),
    searchParams: (values) =>
      Object.fromEntries(Object.entries(urlValuesOf(codecOf, values)).filter((entry): entry is [string, string] => entry[1] !== null)),
  };
}
