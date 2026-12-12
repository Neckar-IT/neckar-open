/**
 * Imports
 */

import { type QueryResult } from "@neckar-hub/typescript-react-query";
import { type RestResponse } from "@neckar-hub/typescript-utils/rest";
import { BadResponseFallback } from "./BadResponseFallback";
import { QueriesResolved } from "./QueriesResolved";
import { requireGoodResponse } from "./requireGoodResponse";

/**
 * Helper type to extract the success data type from each element of the query results tuple.
 */
type ExtractSuccessResponseData<T extends readonly QueryResult<TResponse>[], TResponse extends RestResponse<unknown>> = {
  [K in keyof T]: T[K] extends QueryResult<RestResponse<infer TData>> ? TData : never;
};

/**
 * Top layer of the `Queries*` hierarchy: builds on `QueriesResolved`, which in turn
 * builds on `QueriesRaw`. Any behavior added to `QueriesRaw` (dev validation, telemetry,
 * logging) propagates transitively through this component.
 *
 * Blocks on Pending, handles failure responses, and passes only the success data to children.
 *
 * - Pending: renders [pending], by default `<LoadingIndicator />` (via QueriesResolved)
 * - Fetching/Success + bad/NotFound: renders `<BadResponseFallback />`
 * - Fetching/Success + other bad response: throws (caught by ErrorBoundary)
 * - Fetching/Success + good: calls children with `T[]` (extracted data)
 *
 * This is the simplest abstraction level — children only receive the data,
 * no query metadata.
 */
export function QueriesData<T extends readonly QueryResult<TResponse>[], TResponse extends RestResponse<unknown>>({
  queries,
  pending,
  children,
}: {
  queries: [...T]; // Force tuple inference
  /**
   * Shows while a query is pending, by default `<LoadingIndicator />`. A details view passes itself without its entity: every
   * entity property renderer shows a `TextSkeleton` for an entity that is `undefined`.
   */
  pending?: React.ReactElement;
  children: (data: ExtractSuccessResponseData<T, TResponse>) => React.ReactElement;
}) {
  return (
    <QueriesResolved<T, TResponse> pending={pending} queries={queries}>
      {(queryResultsSuccess) => {
        const data = [];
        for (const result of queryResultsSuccess) {
          try {
            requireGoodResponse(result);
          } catch (error: unknown) {
            return <BadResponseFallback error={error} />;
          }
          data.push(result.response.data);
        }

        return children(data as ExtractSuccessResponseData<T, TResponse>);
      }}
    </QueriesResolved>
  );
}
