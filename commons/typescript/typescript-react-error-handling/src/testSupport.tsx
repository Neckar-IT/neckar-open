import { type QueryClient, QueryClientProvider } from "@neckar-hub/typescript-react-query";
import { disableGcTimer } from "@neckar-hub/typescript-react-query/test-support";
import { render, type RenderResult } from "@testing-library/react";
import type { ReactElement } from "react";
import { onTestFinished, vi } from "vitest";
import { GlobalErrorHandler } from "./global-error-handler/GlobalErrorHandler";

/**
 * Renders `element` below the `GlobalErrorHandler`, with `console.error` mute until the test finishes.
 * Changes the defaults of `queryClient`: a retry has no delay and `gcTime` is `Infinity`.
 * The test setup initializes i18next; without it the error page stays suspended.
 */
export function renderUnderGlobalErrorHandler(element: ReactElement, queryClient: QueryClient): RenderResult {
  const consoleError = vi.spyOn(console, "error").mockImplementation(() => undefined);
  onTestFinished(() => consoleError.mockRestore());

  disableGcTimer(queryClient);
  const defaultOptions = queryClient.getDefaultOptions();
  queryClient.setDefaultOptions({ ...defaultOptions, queries: { ...defaultOptions.queries, retryDelay: 0 } });

  return render(
    <GlobalErrorHandler versionInfo={{ imageDigest: "sha256:test", imageDigestShort: "test" }}>
      <QueryClientProvider client={queryClient}>{element}</QueryClientProvider>
    </GlobalErrorHandler>,
  );
}
