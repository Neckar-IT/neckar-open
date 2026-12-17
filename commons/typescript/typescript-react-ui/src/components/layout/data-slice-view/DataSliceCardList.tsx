import { QueryStatus, type QueryResult } from "@neckar-hub/typescript-react-query";
import type { DataSliceController, DataSliceParams } from "@neckar-hub/typescript-react-utils/data-slice-filters";
import { DEFAULT_PAGE_SIZE } from "@neckar-hub/typescript-react-utils/search-params";
import { isBadResponseType, unexpectedRestResponseTypeError } from "@neckar-hub/typescript-utils/rest";
import { Fragment, type ReactElement, type ReactNode } from "react";
import { BadResponseError } from "../../../query-handling/BadResponseError";
import { BadResponseFallback } from "../../../query-handling/BadResponseFallback";
import { Skeleton } from "../../primitives/skeleton/Skeleton";
import { ListEntryCard, ListEntryStack } from "../list-entry-card";
import type { TableResponse } from "./DataSliceTable";
import { DataSliceView } from "./DataSliceView";

/** The part of a `DataSliceController` the card list reads and writes; the order of the cards comes from the response. */
type CardListController = Pick<DataSliceController<DataSliceParams<unknown>, unknown>, "params" | "setPagination">;

export interface DataSliceCardListProps<ItemType, FilterState = unknown> {
  query: QueryResult<TableResponse<ItemType, FilterState>>;
  dataSliceController: CardListController;
  /** One `ListEntryCard` per item. */
  renderItem: (item: ItemType) => ReactNode;
  itemKey: (item: ItemType) => string;
  /** Shown while the slice holds no record at all. */
  empty?: ReactNode;
  className?: string;
  "data-slot"?: string;
}

/**
 * A paged data slice as a stack of cards with the pagination below: the card counterpart of `DataSliceTable`.
 * While pending, it shows one skeleton card per row of the page size.
 */
export function DataSliceCardList<ItemType, FilterState = unknown>({
  query,
  dataSliceController,
  renderItem,
  itemKey,
  empty,
  className,
  "data-slot": dataSlot = "data-slice-card-list",
}: DataSliceCardListProps<ItemType, FilterState>): ReactElement {
  switch (query.status) {
    case QueryStatus.Pending:
      return (
        <DataSliceView data-slot={dataSlot} className={className} hideBorder pending>
          <SkeletonCards count={dataSliceController.params.pageSize ?? DEFAULT_PAGE_SIZE} />
        </DataSliceView>
      );
    case QueryStatus.Fetching:
    case QueryStatus.Success: {
      const response = query.response;
      if (response.type === "good") {
        return (
          <DataSliceView
            data-slot={dataSlot}
            className={className}
            hideBorder
            paginationInfo={response.paginationInfo}
            onPaginationParamsChange={dataSliceController.setPagination}
            empty={empty}
          >
            <ListEntryStack>
              {response.data.map((item) => (
                <Fragment key={itemKey(item)}>{renderItem(item)}</Fragment>
              ))}
            </ListEntryStack>
          </DataSliceView>
        );
      }
      if (isBadResponseType(response.type)) {
        return <BadResponseFallback error={new BadResponseError({ badType: response.type })} />;
      }
      throw unexpectedRestResponseTypeError(response.type);
    }
    default: {
      const unexpected: never = query;
      throw new Error(`Unexpected query status: ${JSON.stringify(unexpected)}`);
    }
  }
}

function SkeletonCards({ count }: { count: number }): ReactElement {
  return (
    <ListEntryStack aria-busy={true}>
      {Array.from({ length: count }, (_, index) => (
        <ListEntryCard key={index} data-testid="skeleton-card">
          <Skeleton className="h-5 w-2/3" />
          <Skeleton className="h-4 w-1/2" />
        </ListEntryCard>
      ))}
    </ListEntryStack>
  );
}
