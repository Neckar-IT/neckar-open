import { cn } from "cn";
import { useMemo, type ReactElement } from "react";
import { ContainerViewSwitch } from "../../layout/container-view-switch";
import { Skeleton } from "../../primitives/skeleton/Skeleton";
import { SkeletonTable } from "../table";
import { RESPONSIVE_TABLE_CARDS_SLOT, type ResponsiveTableConfig } from "./ResponsiveTable";
import { stateToneCardBorderClass } from "./stateToneCardBorderClass";

export interface SkeletonResponsiveTableProps<ItemType, SortCriteria> {
  config: ResponsiveTableConfig<ItemType, SortCriteria>;
  /**
   * Number of placeholder rows / cards to render. Should match the page size of the surrounding
   * pagination (typically `dataSliceController.params.pageSize`).
   */
  rowCount: number;
  className?: string;
  "data-slot"?: string;
}

/**
 * Skeleton placeholder for [ResponsiveTable] — same column / card structure as the resolved view,
 * animated placeholder blocks instead of cell content. Used by [DataSliceTable] in pending mode to
 * keep the layout stable while the data loads.
 */
export function SkeletonResponsiveTable<ItemType, SortCriteria>({
  config,
  rowCount,
  className,
  "data-slot": dataSlot = "skeleton-responsive-table",
}: SkeletonResponsiveTableProps<ItemType, SortCriteria>): ReactElement {
  return (
    <ContainerViewSwitch
      data-slot={dataSlot}
      className={className}
      narrowView={<SkeletonCardView config={config} rowCount={rowCount} />}
      wideView={<SkeletonTable config={config} rowCount={rowCount} />}
    />
  );
}

/**
 * Card view skeleton for a container narrower than 48rem — mirrors the [CardView] in [ResponsiveTable].
 */
function SkeletonCardView<ItemType, SortCriteria>({
  config,
  rowCount,
}: {
  config: ResponsiveTableConfig<ItemType, SortCriteria>;
  rowCount: number;
}): ReactElement {
  const hasPrimaryHeader = useMemo(() => config.columns.some((col) => col.viewOnMobile === "primary-header"), [config.columns]);
  const hasSecondaryHeader = useMemo(() => config.columns.some((col) => col.viewOnMobile === "secondary-header"), [config.columns]);
  const detailColumns = useMemo(
    () =>
      config.columns.filter(
        (col) => col.viewOnMobile !== "none" && col.viewOnMobile !== "primary-header" && col.viewOnMobile !== "secondary-header",
      ),
    [config.columns],
  );

  return (
    <div data-slot={RESPONSIVE_TABLE_CARDS_SLOT} className="divide-border divide-y">
      {Array.from({ length: rowCount }, (_, rowIndex) => (
        <div key={rowIndex} className={cn("p-4", config.rowTone ? stateToneCardBorderClass.neutral : undefined)}>
          {hasPrimaryHeader || hasSecondaryHeader ? (
            <div className="flex items-center justify-between pb-1">
              {hasPrimaryHeader ? <Skeleton className="h-5 w-1/2" /> : null}
              {hasSecondaryHeader ? <Skeleton className="h-4 w-1/4" /> : null}
            </div>
          ) : null}
          {detailColumns.length > 0 ? (
            <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1">
              {detailColumns.map((col) => (
                <div key={col.id} className="contents">
                  <dt>
                    <Skeleton className="h-3 w-20" />
                  </dt>
                  <dd>
                    <Skeleton className="h-4 w-2/3" />
                  </dd>
                </div>
              ))}
            </dl>
          ) : null}
        </div>
      ))}
    </div>
  );
}
