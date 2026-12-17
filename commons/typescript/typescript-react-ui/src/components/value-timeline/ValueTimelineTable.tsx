import type { QueryResult } from "@neckar-hub/typescript-react-query";
import { type PriceTimelineEntriesFilterCriteriaState, ValueTimelineEntryStatus } from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactNode } from "react";
import { ActionButton, type Action } from "../actions";
import type { ResponsiveColumnDefinition } from "../data-display/responsive-table";
import { dateTimeRangeFilter, enumFilter, Filters } from "../filters/table-filters";
import { DataSliceTable, type DataSliceTableConfig, DataSliceToolbar, type TableResponse } from "../layout/data-slice-view";
import type { TimelineEntryLike } from "./timeline.types";
import type { TimelineDataSliceController, TimelineDataSliceParams } from "./timelineDataSliceController";
import { TimelineEntryBadge } from "./TimelineEntryBadge";
import { rowActionsColumn, statusColumn, type TimelineSortKey, validFromColumn } from "./timelineEntryTableColumns";

/**
 * The answer of a timeline's entries endpoint: in the good case the page of entries and `currentValidFrom`, the `validFrom`
 * of the entry in effect, which decides the status badge of each row and whether the row offers its actions.
 */
export type ValueTimelineTableResponse<TEntry extends TimelineEntryLike> =
  | (Extract<TableResponse<TEntry, PriceTimelineEntriesFilterCriteriaState>, { type: "good" }> & { currentValidFrom: string | null })
  | Exclude<TableResponse<TEntry, PriceTimelineEntriesFilterCriteriaState>, { type: "good" }>;

type ValueTimelineTableProps<TEntry extends TimelineEntryLike> = {
  className?: string;
  "data-slot"?: string;
  /**
   * Rendered at the start of the table toolbar, opposite the add-entry action.
   * The timeline pages pass their summary headline here so the current-value summary shares the
   * toolbar row with the add button.
   */
  toolbarStart?: ReactNode;
  query: QueryResult<ValueTimelineTableResponse<TEntry>>;
  /**
   * The columns that render the entry's value, inserted between the `validFrom` and the
   * row-actions column. This is the only part of the table that depends on the value type — a
   * single price column for a price timeline, several for a structured value.
   */
  valueColumns: ResponsiveColumnDefinition<TEntry, TimelineSortKey>[];
  addEntryAction: Action;
  dataSliceController: TimelineDataSliceController<TimelineDataSliceParams>;
  /** Renders the actions of a future-dated row; see [rowActionsColumn]. */
  rowActions: (entry: TEntry) => ReactNode;
};

/**
 * Status, `validFrom`, the future-only row-actions column and the filters `minValidFrom` and `status` come from this
 * component; the value columns and the actions of a row are passed in by the instantiation.
 */
export function ValueTimelineTable<TEntry extends TimelineEntryLike>({
  className,
  "data-slot": dataSlot = "value-timeline-table",
  toolbarStart,
  query,
  valueColumns,
  addEntryAction,
  dataSliceController,
  rowActions,
}: ValueTimelineTableProps<TEntry>): React.ReactElement {
  const currentValidFrom: string | null = query.response?.type === "good" ? query.response.currentValidFrom : null;

  const config: DataSliceTableConfig<TEntry, TimelineSortKey, PriceTimelineEntriesFilterCriteriaState> = {
    columns: [statusColumn({ currentValidFrom }), validFromColumn(), ...valueColumns, rowActionsColumn({ currentValidFrom, rowActions })],
    toolbar: () => (
      <DataSliceToolbar
        filters={
          <>
            {toolbarStart}
            <Filters
              primary={[
                dateTimeRangeFilter(dataSliceController, { from: "minValidFrom", label: "timeline.fields.validFrom" }),
                enumFilter(dataSliceController, {
                  param: "status",
                  label: "timeline.fields.status",
                  values: ValueTimelineEntryStatus,
                  enumName: "ValueTimelineEntryStatus",
                  // The generated `Get*TimelineFor*Params` type `status` as a string; the options are the enum's values.
                  renderOption: (status) => <TimelineEntryBadge status={status as ValueTimelineEntryStatus} />,
                }),
              ]}
            />
          </>
        }
        // Bottom-align the action to the (taller) summary at the start of the toolbar so both share one baseline
        // and the same gap above the table, instead of the button floating at the top of the toolbar row.
        actions={<ActionButton action={addEntryAction} variant="default" className="@3xl:self-end" />}
      />
    ),
  };

  return (
    <DataSliceTable data-slot={dataSlot} query={query} dataSliceController={dataSliceController} config={config} className={className} />
  );
}
