import { ArchiveFilter } from "@neckar-hub/typescript-utils/openapi-types";
import { act, renderHook } from "@testing-library/react";
import { NuqsTestingAdapter, type UrlUpdateEvent } from "nuqs/adapters/testing";
import type { PropsWithChildren, ReactElement } from "react";
import { describe, expect, it, vi } from "vitest";
import { createDataSliceControllerHooks } from "./createDataSliceControllerHooks";
import type { DataSliceParams } from "./DataSliceController";
import { archiveParam, enumParam, integerParam, stringParam } from "./paramCodecs";

const BookSortCriteria = { Title: "Title", Year: "Year" } as const;
type BookSortCriteria = (typeof BookSortCriteria)[keyof typeof BookSortCriteria];

const BookScope = { freeText: "freeText", minYear: "minYear" } as const;
type BookScope = (typeof BookScope)[keyof typeof BookScope];

interface BookParams extends DataSliceParams<BookSortCriteria> {
  archiveFilter?: ArchiveFilter;
  freeText?: string;
  minYear?: number;
  scope?: BookScope;
}

const bookDataSliceControllerHooks = createDataSliceControllerHooks<BookParams>(
  {
    archiveFilter: archiveParam(),
    freeText: stringParam(),
    minYear: integerParam(),
    scope: enumParam(BookScope),
  },
  BookSortCriteria,
);

function makeWrapper(searchParams: string, onUrlUpdate: (event: UrlUpdateEvent) => void = () => {}) {
  return function Wrapper({ children }: PropsWithChildren): ReactElement {
    return (
      <NuqsTestingAdapter hasMemory searchParams={searchParams} onUrlUpdate={onUrlUpdate}>
        {children}
      </NuqsTestingAdapter>
    );
  };
}

describe("createDataSliceControllerHooks", () => {
  it("reads filter, pagination and sorting from the URL", () => {
    const { result } = renderHook(() => bookDataSliceControllerHooks.useFromUrl(), {
      wrapper: makeWrapper("?freeText=Dune&minYear=1965&archiveFilter=All&sortBy=Year&sortOrder=Desc&pageIndex=1"),
    });

    expect(result.current.params).toEqual({
      pageIndex: 1,
      pageSize: 10,
      sortBy: BookSortCriteria.Year,
      sortOrder: "Desc",
      archiveFilter: ArchiveFilter.All,
      freeText: "Dune",
      minYear: 1965,
    });
  });

  it("reads the prefixed URL keys only", () => {
    const { result } = renderHook(() => bookDataSliceControllerHooks.useFromUrl("books"), {
      wrapper: makeWrapper("?booksFreeText=Dune&freeText=ignored"),
    });

    expect(result.current.params.freeText).toBe("Dune");
  });

  it("starts the state controller at the codec defaults and changes it without a URL update", async () => {
    const onUrlUpdate = vi.fn<(event: UrlUpdateEvent) => void>();
    const { result } = renderHook(() => bookDataSliceControllerHooks.useFromState(), {
      wrapper: makeWrapper("?freeText=Dune", onUrlUpdate),
    });

    expect(result.current.params).toMatchObject({ pageIndex: 0, archiveFilter: ArchiveFilter.OnlyActive, freeText: undefined });

    await act(async () => {
      result.current.setParam("minYear", 1970);
    });

    expect(result.current.params.minYear).toBe(1970);
    expect(onUrlUpdate).not.toHaveBeenCalled();
  });

  it("reads every value of the search params back unchanged", () => {
    const values = { freeText: "Dune", minYear: 1965, scope: BookScope.minYear, archiveFilter: ArchiveFilter.All };
    const searchParams = bookDataSliceControllerHooks.searchParams(values);

    const { result } = renderHook(() => bookDataSliceControllerHooks.useFromUrl(), {
      wrapper: makeWrapper(`?${new URLSearchParams(searchParams).toString()}`),
    });

    expect(searchParams).toEqual({ freeText: "Dune", minYear: "1965", scope: "minYear", archiveFilter: "All" });
    expect(result.current.params).toMatchObject(values);
  });

  it("leaves the default value, undefined and an empty text out of the search params", () => {
    expect(
      bookDataSliceControllerHooks.searchParams({ archiveFilter: ArchiveFilter.OnlyActive, freeText: undefined, minYear: 1965 }),
    ).toEqual({ minYear: "1965" });
    expect(bookDataSliceControllerHooks.searchParams({ freeText: "" })).toEqual({});
  });

  it("refuses a parameter outside the definition in the search params", () => {
    expect(() => bookDataSliceControllerHooks.searchParams({ unknownParam: "x" } as Partial<BookParams>)).toThrow(
      'No codec for the parameter "unknownParam"',
    );
  });
});
