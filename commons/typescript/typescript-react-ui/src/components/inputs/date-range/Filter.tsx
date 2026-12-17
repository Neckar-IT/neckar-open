import { useDateTimeFormatter } from "@neckar-hub/typescript-react-i18n";
import { useNow } from "@neckar-hub/typescript-react-utils/providers";
import { cn } from "cn";
import { CalendarIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import type { RangeBounds } from "../../filters/filter-by-number-range";
import { FilterTrigger, useRangeText } from "../../filters/filter-trigger";
import { Popover, PopoverContent, PopoverTrigger } from "../../primitives/popover";
import { DatePicker } from "../date";
import { type DateRangePresets, last7Days, last30Days, thisMonth } from "./presets";

/**
 * Where a picked day lands: `Date` keeps local midnight for a `LocalDate` column, `DateTime` takes the start of the
 * first and the end of the last day for an `Instant` column.
 */
export type DateRangeResolution = "Date" | "DateTime";

/** An inclusive range of days; an open end is `undefined`. */
export interface OpenDateRange {
  from?: Date | undefined;
  to?: Date | undefined;
}

export interface FilterByDateRangeProps {
  /** Translated. */
  label: string;
  value: OpenDateRange;
  onChange: (value: OpenDateRange) => void;
  /** `Inline` is a filter button with presets and two dates in a popover, `Panel` the same without the button. Defaults to `Inline`. */
  form?: "Inline" | "Panel";
  /** Defaults to `Date`. */
  resolution?: DateRangeResolution;
  /** The ends the filter has a parameter for; a one-sided bound shows one date and no presets. Defaults to `Both`. */
  bounds?: RangeBounds;
  /** Defaults to `last7Days`, `last30Days` and `thisMonth`; `[]` shows none. */
  presets?: DateRangePresets | undefined;
  className?: string | undefined;
  "data-slot"?: string;
}

/**
 * Filter control for an inclusive range of calendar days with up to three presets such as "Letzte 7 Tage"; "today"
 * comes from `NowProvider`.
 *
 * Use it for `LocalDate` columns; `FilterByDateTimeRange` is the variant for `Instant` columns.
 */
export function FilterByDateRange({
  form = "Inline",
  resolution = "Date",
  "data-slot": dataSlot = "filter-by-date-range",
  ...props
}: FilterByDateRangeProps): React.ReactElement {
  const valueText = useDateRangeText()(props.value);

  switch (form) {
    case "Inline":
      return (
        <Popover>
          <PopoverTrigger asChild>
            <FilterTrigger
              data-slot={dataSlot}
              icon={CalendarIcon}
              label={props.label}
              valueText={valueText}
              active={valueText !== undefined}
              onClear={() => props.onChange({})}
              className={props.className}
            />
          </PopoverTrigger>
          <PopoverContent align="start" className="w-auto max-w-[min(24rem,calc(100vw-2rem))] p-3">
            <DateRangeFields {...props} resolution={resolution} />
          </PopoverContent>
        </Popover>
      );
    case "Panel":
      return <DateRangeFields {...props} data-slot={dataSlot} resolution={resolution} />;
    default:
      throw new Error(`Unexpected value in Switch Statement: form`);
  }
}

function DateRangeFields({
  label,
  value,
  onChange,
  resolution,
  bounds = "Both",
  presets = [last7Days, last30Days, thisMonth],
  className,
  "data-slot": dataSlot,
}: Omit<FilterByDateRangeProps, "form"> & { resolution: DateRangeResolution }): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const today = startOfDay(useNow());

  const setRange = (from: Date | undefined, to: Date | undefined) => {
    switch (resolution) {
      case "Date":
        onChange({ from: from === undefined ? undefined : startOfDay(from), to: to === undefined ? undefined : startOfDay(to) });
        break;
      case "DateTime":
        onChange({ from: from === undefined ? undefined : startOfDay(from), to: to === undefined ? undefined : endOfDay(to) });
        break;
      default:
        throw new Error(`Unexpected value in Switch Statement: resolution`);
    }
  };

  return (
    <div data-slot={dataSlot} className={cn("flex flex-col gap-3", className)}>
      {bounds !== "Both" || presets.length === 0 ? null : (
        <div className="flex flex-wrap gap-2">
          {presets.map((preset) => (
            <button
              key={preset.label}
              type="button"
              className="border-input bg-background hover:border-primary/40 focus-visible:ring-ring/50 min-h-9 rounded-full border px-3 text-sm outline-none focus-visible:ring-3"
              onClick={() => {
                const { from, to } = preset.range(today);
                setRange(from, to);
              }}
            >
              {t(preset.label)}
            </button>
          ))}
        </div>
      )}
      <div className="flex items-center gap-2">
        {bounds === "Upper" ? null : (
          <DatePicker
            className="h-11 min-w-36 flex-1 md:h-9"
            ariaLabel={t({ key: "filterBar.lowerBound", options: { label } })}
            value={value.from === undefined ? undefined : startOfDay(value.from)}
            max={value.to}
            onChange={(from) => setRange(from, value.to)}
          />
        )}
        {bounds === "Both" ? <span aria-hidden>–</span> : null}
        {bounds === "Lower" ? null : (
          <DatePicker
            className="h-11 min-w-36 flex-1 md:h-9"
            ariaLabel={t({ key: "filterBar.upperBound", options: { label } })}
            value={value.to === undefined ? undefined : startOfDay(value.to)}
            min={value.from}
            onChange={(to) => setRange(value.from, to)}
          />
        )}
      </div>
    </div>
  );
}

/**
 * The text of a date range in a filter button and in a chip, e.g. "01.09.2026 – 30.09.2026".
 */
export function useDateRangeText(): (value: OpenDateRange) => string | undefined {
  const rangeText = useRangeText();
  const formatDate = useDateTimeFormatter("date");
  return (value) => rangeText(formatDate(value.from), formatDate(value.to));
}

function startOfDay(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

function endOfDay(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate(), 23, 59, 59, 999);
}
