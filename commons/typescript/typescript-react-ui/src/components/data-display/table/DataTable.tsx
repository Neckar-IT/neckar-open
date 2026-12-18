import { flexRender, type Renderable } from "@neckar-hub/typescript-react-utils/render";
import type { OnSortingParamsChange, SortingParams } from "@neckar-hub/typescript-react-utils/search-params";
import { isDefined } from "@neckar-hub/typescript-utils/lang";
import { SortOrder } from "@neckar-hub/typescript-utils/openapi-types";
import { cn } from "cn";
import { Link } from "react-router";
import { SortingToggle, type SortingIconVariant } from "../../actions/sorting-toggle";
import { Table as TableRoot, TableHeader, TableRow, TableHead, TableBody, TableCell } from "../../primitives/table";
import { ColorDot } from "../color-dot";
import { resolveRowKey } from "./resolveRowKey";
import type { StateTone } from "./stateTone";

export interface HeaderContext<SortCriteria = unknown> {
  column: {
    id: string;
    sortBy?: SortCriteria;
  };
  sorting: SortingParams<SortCriteria> | undefined;
}

/**
 * By default the table will distribute the columns evenly (relativeWidth = 1).
 * You have two options to customize the column widths:
 * 1. fixedWidth: Specify a fixed width as absolute CSS length, e.g. "100px". The column takes up exactly that much space.
 * 2. relativeWidth: The column's share of the width left after the fixed columns.
 */
type ColumnWidthProps =
  | { fixedWidth: string; relativeWidth?: never }
  | { relativeWidth: number; fixedWidth?: never }
  | { fixedWidth?: never; relativeWidth?: never };

/**
 * Defines a column in the table
 */
export type ColumnDefinition<ItemType, SortCriteria = never> = {
  id: string;
  header?: Renderable<HeaderContext>;
  headerClassName?: string;
  /**
   * The enum property, which is used to sort this column. If provided, the header will render a button that allows sorting by this column.
   */
  sortBy?: SortCriteria;
  sortingIconVariant?: SortingIconVariant;
  cell: (item: ItemType) => React.ReactNode;
  cellClassName?: string;
  /**
   * The column grows to the widest content of its cells and never clips it. Set it on a column whose cell shows a badge,
   * a status dropdown or another value that is unreadable when cut. A column without it clips its content at the
   * boundary its width sets, so a long name, e-mail or URL keeps the other columns in place.
   */
  fitContent?: boolean;
} & ColumnWidthProps;

export type TableConfig<ItemType, SortCriteria = never> = {
  rowLink?: (item: ItemType) => string;
  columns: ColumnDefinition<ItemType, SortCriteria>[];
  /**
   * Classes for the row itself, so a table whose rows are not all of one kind can set one off.
   * `cellClassName` lands inside a cell and reaches neither the row background nor its borders.
   */
  rowClassName?: (item: ItemType, index: number) => string | undefined;
  /**
   * State of the row: a dot in a narrow column in front of the configured columns, on a card of `ResponsiveTable` the left border.
   * Every row carries `data-tone`. The dot is `aria-hidden`, so a cell of the row names the state as text.
   */
  rowTone?: (item: ItemType) => StateTone;
  /**
   * Optional override for the row height in pixels — used by skeleton/loading renderers to match the
   * height of real rows so there is no layout shift when data resolves. Leave unset to use the
   * default row height (`TableCell` uses `h-14` = 56px). Set this only when row content forces a
   * larger height (e.g. multi-line cells).
   */
  estimatedRowHeight?: number;
};

export interface TableProps<ItemType, SortCriteria = never> {
  /**
   * An array of objects to be rendered as rows in the table.
   *
   * Please make sure, that every item has an `id: string` property, which can be used as key for the rows. Otherwise the index is used,
   * which can lead to performance issues and bugs when the data changes.
   */
  data: ItemType[];
  config: TableConfig<ItemType, SortCriteria>;
  /**
   * The enum property, which currently sorts the data in the table.
   */
  sortBy?: SortCriteria;
  /**
   * The current sort order
   */
  sortOrder?: SortOrder;
  /**
   * Callback function that is triggered when the user changes the sorting by clicking on the sorting toggle button in the column header.
   */
  onSortingParamsChange?: OnSortingParamsChange<SortCriteria>;
  className?: string;
  "data-slot"?: string;
}

/**
 * DataTable component where you pass in the data and columnDefinitions and it will render the table.
 */
export function DataTable<ItemType, SortCriteria>({
  data,
  config,
  sortBy,
  sortOrder,
  onSortingParamsChange,
  className,
  "data-slot": dataSlot = "data-table",
}: TableProps<ItemType, SortCriteria>): React.ReactElement {
  const hasHeaders = config.columns.some((column) => column.header !== undefined);

  const totalRelative = config.columns.reduce((sum, col) => (col.fixedWidth === undefined ? sum + (col.relativeWidth ?? 1) : sum), 0);

  const sortingParams: SortingParams<SortCriteria> | undefined = isDefined(sortBy)
    ? { sortBy: sortBy, sortOrder: sortOrder ?? SortOrder.Asc }
    : undefined;

  // The automatic table layout keeps a column at least as wide as the content of its cells, and the `<colgroup>` widths
  // distribute the rest. A clipping column wraps its content in `w-0 min-w-full overflow-hidden`: the zero width keeps an
  // unbroken value (long e-mail, URL) out of the column's minimum, the full minimum width stretches the wrapper to the
  // column, and the hidden overflow stops the value at the boundary instead of painting over the next column.
  // The automatic layout lets percentage columns take a fixed column's width down to its content; the zero-width wrapper
  // has no content width, so every cell of a fixed column sets its width as `min-width`.
  return (
    <TableRoot data-slot={dataSlot} className={className}>
      <colgroup>
        {config.rowTone ? <col style={{ width: rowToneColumnWidth }} /> : null}
        {config.columns.map((column) => {
          if (column.fixedWidth !== undefined) {
            return <col key={column.id} style={{ width: column.fixedWidth }} />;
          }
          const relative = column.relativeWidth ?? 1;
          const widthPercent = totalRelative > 0 ? (relative / totalRelative) * 100 : undefined;
          return <col key={column.id} style={{ width: widthPercent !== undefined ? `${widthPercent}%` : undefined }} />;
        })}
      </colgroup>
      {hasHeaders ? (
        <TableHeader>
          <TableRow className="hover:bg-transparent data-[state=selected]:bg-transparent">
            {config.rowTone ? <TableHead data-slot="row-tone-header" className="px-0" style={rowToneColumnStyle} /> : null}
            {config.columns.map((column) => (
              <TableHead key={column.id} style={fixedColumnStyle(column)}>
                <div className={cn("flex items-center gap-2", { "w-0 min-w-full": !column.fitContent }, column.headerClassName)}>
                  <div className="min-w-0 overflow-hidden">
                    {flexRender(column.header, {
                      column: { id: column.id, sortBy: column.sortBy },
                      sorting: sortingParams,
                    })}
                  </div>
                  {onSortingParamsChange && isDefined(column.sortBy) ? (
                    <SortingToggle
                      sortBy={column.sortBy}
                      sortingParams={sortingParams}
                      onSortingParamsChange={onSortingParamsChange}
                      iconVariant={column.sortingIconVariant}
                    />
                  ) : null}
                </div>
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
      ) : null}
      <TableBody>
        {data.map((item, index) => {
          const tone = config.rowTone?.(item);
          return (
            <TableRow
              key={resolveRowKey(item, index)}
              data-row-index={index}
              data-tone={tone}
              className={config.rowClassName?.(item, index)}
            >
              {tone === undefined ? null : (
                <TableCell data-slot="row-tone-cell" className="p-0" style={rowToneColumnStyle}>
                  <RowLink item={item} linkTo={config.rowLink} fitContent decorative className="px-0">
                    <RowToneDot tone={tone} />
                  </RowLink>
                </TableCell>
              )}
              {config.columns.map((column) => (
                <TableCell key={column.id} className={cn({ "p-0": config.rowLink })} style={fixedColumnStyle(column)}>
                  {config.rowLink ? (
                    <RowLink item={item} linkTo={config.rowLink} fitContent={column.fitContent} className={column.cellClassName}>
                      {column.cell(item)}
                    </RowLink>
                  ) : (
                    <div className={cn({ [clipToColumn]: !column.fitContent }, column.cellClassName)}>{column.cell(item)}</div>
                  )}
                </TableCell>
              ))}
            </TableRow>
          );
        })}
      </TableBody>
    </TableRoot>
  );
}

/** `relativeWidth` of the configured columns divides the width that is left after this one. */
export const rowToneColumnWidth = "2rem";

const rowToneColumnStyle: React.CSSProperties = { minWidth: rowToneColumnWidth };

function RowToneDot({ tone }: { tone: StateTone }): React.ReactElement | null {
  return tone === "neutral" ? null : <ColorDot color={`var(--state-${tone})`} className="mx-auto flex" />;
}

/**
 * Classes of a wrapper that fills its column and clips what is wider; see the layout comment in {@link DataTable}.
 */
const clipToColumn = "w-0 min-w-full overflow-hidden";

function fixedColumnStyle(column: ColumnWidthProps): React.CSSProperties | undefined {
  return column.fixedWidth === undefined ? undefined : { minWidth: column.fixedWidth };
}

/**
 * Prop Types for the RowLink component
 */
type RowLinkProps<ItemType> = React.PropsWithChildren<{
  item: ItemType;
  linkTo?: (item: ItemType) => string;
  fitContent?: boolean;
  /** Hides a link without text from the tab order and assistive technology; the other cells link to the same target. */
  decorative?: boolean;
  className?: string;
}>;

/**
 * Renders a table row as a link if the `linkTo` function is provided.
 */
function RowLink<ItemType>(props: RowLinkProps<ItemType>): React.ReactElement {
  if (props.linkTo === undefined) {
    return <>{props.children}</>;
  }

  const linkTo = props.linkTo(props.item);

  // A clipping `<Link>` fills its column like the wrapper of the non-link branch, and the inner wrapper clips at the
  // padding. `className` also stays on `<Link>` so caller overrides like `py-0` still reach the row padding.
  return (
    <Link
      className={cn("flex min-h-14 items-center px-4 py-1", props.fitContent ? "w-full" : clipToColumn, props.className)}
      to={linkTo}
      tabIndex={props.decorative ? -1 : undefined}
      aria-hidden={props.decorative ? true : undefined}
    >
      <div className={cn("flex-1", { "min-w-0 overflow-hidden": !props.fitContent }, props.className)}>{props.children}</div>
    </Link>
  );
}
