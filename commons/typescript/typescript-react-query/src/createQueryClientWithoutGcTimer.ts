import type { QueryClient } from "@tanstack/react-query";
import { createQueryClient } from "./createQueryClient";
import { disableGcTimer } from "./disableGcTimer";

/**
 * A query client whose queries and mutations start no garbage-collection timer, so no timer outlives a test.
 */
export function createQueryClientWithoutGcTimer(): QueryClient {
  const queryClient = createQueryClient();
  disableGcTimer(queryClient);
  return queryClient;
}
