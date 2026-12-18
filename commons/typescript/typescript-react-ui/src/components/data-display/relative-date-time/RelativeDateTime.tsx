import { useRelativeTimeFormatter } from "@neckar-hub/typescript-react-i18n";
import { useNow } from "@neckar-hub/typescript-react-utils/providers";
import { cn } from "cn";
import { NoValue } from "../../text/no-value";
import { FormattedDateTime } from "../formatted-date-time";
import { TwoLineCell } from "../two-line-cell";

/** The age from which a date counts as stale; the fields add up. */
export interface StaleAfter {
  days?: number;
  hours?: number;
}

interface RelativeDateTimeProps {
  date: Date | string | null | undefined;
  /** Without it the date never turns stale. */
  staleAfter?: StaleAfter;
  className?: string;
  "data-slot"?: string;
}

const millisPerHour = 60 * 60 * 1000;

/**
 * Shows the time relative to `useNow()` ("vor 14 Minuten") above the absolute date and time.
 * The relative time turns `text-state-warning` once the date is older than `staleAfter`; a date in the future never does.
 * Computes the relative time per render, so a refetch or a render of the parent updates it.
 */
export function RelativeDateTime({
  date,
  staleAfter,
  className,
  "data-slot": dataSlot = "relative-date-time",
}: RelativeDateTimeProps): React.ReactElement {
  const now = useNow();
  const formatRelative = useRelativeTimeFormatter({ baseDate: now });
  if (date === null || date === undefined) {
    return <NoValue data-slot={dataSlot} className={className} />;
  }
  const dateValue = typeof date === "string" ? new Date(date) : date;
  const stale = staleAfter !== undefined && now.getTime() - dateValue.getTime() > staleAfterMillis(staleAfter);
  return (
    <TwoLineCell
      data-slot={dataSlot}
      data-keep-width
      data-stale={stale ? "" : undefined}
      className={className}
      primary={
        <span data-slot="relative-date-time-relative" className={cn({ "text-state-warning": stale })}>
          {formatRelative(dateValue)}
        </span>
      }
      secondary={<FormattedDateTime data-slot="relative-date-time-absolute" date={dateValue} />}
    />
  );
}

function staleAfterMillis(staleAfter: StaleAfter): number {
  return ((staleAfter.days ?? 0) * 24 + (staleAfter.hours ?? 0)) * millisPerHour;
}
