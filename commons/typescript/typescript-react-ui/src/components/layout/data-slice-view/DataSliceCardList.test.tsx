import { QueryStatus, type QueryResult } from "@neckar-hub/typescript-react-query";
import { DEFAULT_PAGE_SIZE, type OnPaginationParamsChange } from "@neckar-hub/typescript-react-utils/search-params";
import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { describe, expect, it, type Mock, vi } from "vitest";
import { ListEntryCard } from "../list-entry-card";
import { DataSliceCardList } from "./DataSliceCardList";
import type { TableResponse } from "./DataSliceTable";

interface Contraption {
  id: string;
  name: string;
}

function controller(pageSize?: number): { params: { pageSize?: number }; setPagination: Mock<OnPaginationParamsChange> } {
  return { params: { pageSize }, setPagination: vi.fn<OnPaginationParamsChange>() };
}

function queryOf(
  data: Contraption[],
  paginationInfo: { pageIndex: number; pageCount: number; totalElementsCount: number },
): QueryResult<TableResponse<Contraption, unknown>> {
  return {
    status: QueryStatus.Success,
    response: {
      type: "good",
      data,
      paginationInfo: { pageSize: 10, filteredElementsCount: paginationInfo.totalElementsCount, ...paginationInfo },
    },
    meta: undefined,
    queryKey: ["contraptions"],
  };
}

const renderItem = (contraption: Contraption): ReactNode => <ListEntryCard>{contraption.name}</ListEntryCard>;
const itemKey = (contraption: Contraption): string => contraption.id;

describe("DataSliceCardList", () => {
  it("shows one skeleton card per row of the page size while pending", () => {
    const pending: QueryResult<TableResponse<Contraption, unknown>> = {
      status: QueryStatus.Pending,
      response: undefined,
      meta: undefined,
      queryKey: ["contraptions"],
    };

    render(<DataSliceCardList query={pending} dataSliceController={controller(5)} renderItem={renderItem} itemKey={itemKey} />);

    expect(screen.getAllByTestId("skeleton-card")).toHaveLength(5);
  });

  it("shows one skeleton card per row of the default page size without a page size in the params", () => {
    const pending: QueryResult<TableResponse<Contraption, unknown>> = {
      status: QueryStatus.Pending,
      response: undefined,
      meta: undefined,
      queryKey: ["contraptions"],
    };

    render(<DataSliceCardList query={pending} dataSliceController={controller()} renderItem={renderItem} itemKey={itemKey} />);

    expect(screen.getAllByTestId("skeleton-card")).toHaveLength(DEFAULT_PAGE_SIZE);
  });

  it("renders one card per item and the pagination below", () => {
    const query = queryOf(
      [
        { id: "1", name: "Flux Capacitor" },
        { id: "2", name: "Mr. Fusion" },
      ],
      { pageIndex: 2, pageCount: 5, totalElementsCount: 42 },
    );

    render(<DataSliceCardList query={query} dataSliceController={controller()} renderItem={renderItem} itemKey={itemKey} />);

    expect(screen.getByText("Flux Capacitor")).toBeVisible();
    expect(screen.getByText("Mr. Fusion")).toBeVisible();
    expect(screen.queryByRole("table")).toBeNull();
    expect(screen.getByText("Page 3 of 5")).toBeVisible();
  });

  it("asks for the next page on the button of the pagination", async () => {
    const dataSliceController = controller();
    const query = queryOf([{ id: "1", name: "Flux Capacitor" }], { pageIndex: 0, pageCount: 3, totalElementsCount: 25 });
    render(<DataSliceCardList query={query} dataSliceController={dataSliceController} renderItem={renderItem} itemKey={itemKey} />);

    await userEvent.click(screen.getByRole("button", { name: "Go to next Page" }));

    expect(dataSliceController.setPagination).toHaveBeenCalledWith({ pageIndex: 1, pageSize: 10 });
  });

  it("shows the passed empty node while no record exists", () => {
    const query = queryOf([], { pageIndex: 0, pageCount: 0, totalElementsCount: 0 });

    render(
      <DataSliceCardList
        query={query}
        dataSliceController={controller()}
        renderItem={renderItem}
        itemKey={itemKey}
        empty={<p>No contraptions</p>}
      />,
    );

    expect(screen.getByText("No contraptions")).toBeVisible();
  });

  it("shows the fallback of a bad response that reports a missing entity", () => {
    const query: QueryResult<TableResponse<Contraption, unknown>> = {
      status: QueryStatus.Success,
      response: { type: "bad/ContraptionNotFound" },
      meta: undefined,
      queryKey: ["contraptions"],
    };

    render(<DataSliceCardList query={query} dataSliceController={controller()} renderItem={renderItem} itemKey={itemKey} />);

    expect(screen.getByRole("button", { name: "Go Back" })).toBeVisible();
  });
});
