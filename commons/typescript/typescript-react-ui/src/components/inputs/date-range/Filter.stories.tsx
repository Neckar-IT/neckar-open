import { NowProvider } from "@neckar-hub/typescript-react-utils/providers";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { CodeBlock } from "../../data-display/code-block";
import { FilterByDateRange, type FilterByDateRangeProps, type OpenDateRange } from "./Filter";
import { next7Days, next30Days, thisMonth } from "./presets";

const meta = {
  title: "Inputs / Date Range Picker / Filter",
  component: FilterByDateRange,
  args: {
    label: "Liefertermin",
    value: {},
    onChange: () => {},
    form: "Inline",
    resolution: "Date",
    bounds: "Both",
  },
  decorators: [
    (Story) => (
      <NowProvider value={new Date(2026, 9, 5, 9, 30)}>
        <Story />
      </NowProvider>
    ),
  ],
  render: (args) => <StatefulFilter {...args} />,
} satisfies Meta<FilterByDateRangeProps>;

export default meta;

type Story = StoryObj<typeof meta>;

/** Starts with the `value` of the story and shows the picked range below the filter. */
function StatefulFilter({ value: initialValue, ...props }: FilterByDateRangeProps): React.ReactElement {
  const [value, setValue] = useState<OpenDateRange>(initialValue);

  return (
    <div className="flex flex-col items-start gap-8">
      <FilterByDateRange {...props} value={value} onChange={setValue} />
      <CodeBlock>{`value: ${JSON.stringify(value, null, 2)}`}</CodeBlock>
    </div>
  );
}

export const Default: Story = {};

export const WithValue: Story = {
  args: { value: { from: new Date(2026, 8, 1), to: new Date(2026, 8, 30) } },
};

export const Panel: Story = {
  args: { form: "Panel" },
};

export const PanelFuturePresets: Story = {
  args: { form: "Panel", presets: [next7Days, next30Days, thisMonth] },
};

export const PanelWithoutPresets: Story = {
  args: { form: "Panel", presets: [] },
};

export const PanelLowerBound: Story = {
  args: { form: "Panel", bounds: "Lower" },
};

export const PanelUpperBound: Story = {
  args: { form: "Panel", bounds: "Upper" },
};

export const PanelDateTime: Story = {
  args: { form: "Panel", resolution: "DateTime" },
};
