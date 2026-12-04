/** A range of days relative to today, offered by a date range filter as one click. */
export interface DateRangePreset {
  /** Translation key, embedded or from the product. */
  label: string;
  /** Both days are inclusive; `today` is the start of the day. */
  range: (today: Date) => { from: Date; to: Date };
}

/** At most three presets. A union, because `map` over optional tuple elements yields `DateRangePreset | undefined`. */
export type DateRangePresets =
  | readonly []
  | readonly [DateRangePreset]
  | readonly [DateRangePreset, DateRangePreset]
  | readonly [DateRangePreset, DateRangePreset, DateRangePreset];

export const last7Days: DateRangePreset = {
  label: "filterBar.presets.last7Days",
  range: (today) => ({ from: addDays(today, -6), to: today }),
};

export const last30Days: DateRangePreset = {
  label: "filterBar.presets.last30Days",
  range: (today) => ({ from: addDays(today, -29), to: today }),
};

export const next7Days: DateRangePreset = {
  label: "filterBar.presets.next7Days",
  range: (today) => ({ from: today, to: addDays(today, 6) }),
};

export const next30Days: DateRangePreset = {
  label: "filterBar.presets.next30Days",
  range: (today) => ({ from: today, to: addDays(today, 29) }),
};

/** The whole month, including the days after today. */
export const thisMonth: DateRangePreset = {
  label: "filterBar.presets.thisMonth",
  range: (today) => ({
    from: new Date(today.getFullYear(), today.getMonth(), 1),
    to: new Date(today.getFullYear(), today.getMonth() + 1, 0),
  }),
};

function addDays(date: Date, days: number): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
}
