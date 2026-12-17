import { act, renderHook, waitFor } from "@testing-library/react";
import { NuqsTestingAdapter } from "nuqs/adapters/testing";
import type { PropsWithChildren, ReactElement } from "react";
import { describe, expect, it, vi } from "vitest";
import type { SearchParamHistory } from "./searchParamHistory";
import { useStringSearchParam } from "./useStringSearchParam";

describe("useStringSearchParam", () => {
  it.each<[string, SearchParamHistory, SearchParamHistory | undefined]>([
    ["no history", "push", undefined],
    ["history replace", "replace", "replace"],
  ])("writes a change with %s as %s", async (_, written, history) => {
    const onUrlUpdate = vi.fn();
    const wrapper = ({ children }: PropsWithChildren): ReactElement => (
      <NuqsTestingAdapter hasMemory onUrlUpdate={onUrlUpdate} searchParams="">
        {children}
      </NuqsTestingAdapter>
    );
    const { result } = renderHook(() => useStringSearchParam("query", undefined, history), { wrapper });

    await act(async () => result.current[1]("lease"));

    await waitFor(() =>
      expect(onUrlUpdate.mock.calls.at(-1)?.[0]).toMatchObject({ queryString: "?query=lease", options: { history: written } }),
    );
  });
});
