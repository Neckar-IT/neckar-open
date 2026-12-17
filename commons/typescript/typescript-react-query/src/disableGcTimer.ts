import type { QueryClient } from "@tanstack/react-query";

/**
 * Queries and mutations of `queryClient` start no garbage-collection timer, so no timer outlives a test. A query or
 * mutation with a `gcTime` of its own keeps it.
 */
export function disableGcTimer(queryClient: QueryClient): void {
  const defaultOptions = queryClient.getDefaultOptions();
  queryClient.setDefaultOptions({
    ...defaultOptions,
    queries: { ...defaultOptions.queries, gcTime: Infinity },
    mutations: { ...defaultOptions.mutations, gcTime: Infinity },
  });
}
