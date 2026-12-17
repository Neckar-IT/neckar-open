import { I18nProvider } from "@neckar-hub/typescript-react-i18n";
import { createQueryClient, useQuery } from "@neckar-hub/typescript-react-query";
import { httpFailure } from "@neckar-hub/typescript-react-query/test-support";
import { screen, waitFor } from "@testing-library/react";
import type { ReactElement } from "react";
import { describe, expect, it, onTestFinished, vi } from "vitest";
import { renderUnderGlobalErrorHandler } from "./testSupport";

const loadMembers = vi.fn<() => Promise<string>>();

/** `I18nProvider` initializes the i18next singleton, which the error page reads after the failure unmounted the provider. */
const app = (
  <I18nProvider>
    <MembersPage />
  </I18nProvider>
);

function MembersPage(): ReactElement {
  useQuery({ queryKey: ["members"], queryFn: loadMembers });
  return <h1>Members</h1>;
}

describe("renderUnderGlobalErrorHandler", () => {
  it("replaces the page with the error page of a 403 after the retries of the query client", async () => {
    loadMembers.mockReset().mockRejectedValue(httpFailure({ status: 403, url: "/api/members" }));

    renderUnderGlobalErrorHandler(app, createQueryClient());

    expect(await screen.findByText("Request failed with status code 403")).toBeInTheDocument();
    expect(screen.queryByText("Members")).not.toBeInTheDocument();
    expect(loadMembers).toHaveBeenCalledTimes(3);
  });

  it("mutes console.error until the test finishes", () => {
    const originalConsoleError = console.error;
    // Vitest runs the onTestFinished callbacks in reverse order, so this one runs after the restore.
    onTestFinished(() => expect(console.error).toBe(originalConsoleError));

    renderUnderGlobalErrorHandler(<h1>Members</h1>, createQueryClient());

    expect(console.error).not.toBe(originalConsoleError);
  });

  it("disables the garbage-collection timer of the query client", () => {
    const queryClient = createQueryClient();

    renderUnderGlobalErrorHandler(<h1>Members</h1>, queryClient);

    expect(queryClient.getDefaultOptions().queries?.gcTime).toBe(Infinity);
  });

  it("keeps the page for a same-origin 401 that ends the session", async () => {
    loadMembers.mockReset().mockRejectedValue(httpFailure({ status: 401, url: "/api/members" }));
    const queryClient = createQueryClient({ unauthorizedEndsSession: true });

    renderUnderGlobalErrorHandler(app, queryClient);

    await waitFor(() => expect(queryClient.getQueryState(["members"])?.status).toBe("error"));
    expect(screen.getByText("Members")).toBeInTheDocument();
    expect(screen.queryByText("Request failed with status code 401")).not.toBeInTheDocument();
    expect(loadMembers).toHaveBeenCalledOnce();
  });
});
