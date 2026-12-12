/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { VirtualList } from "./VirtualList";

const meta = {
  title: "Data display / VirtualList",
  component: VirtualList,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <VirtualList
      className="h-80 w-80"
      count={10_000}
      label="Rows"
      renderRow={(position) => (
        <li className="h-7 px-2 text-sm" key={position}>
          Row {position}
        </li>
      )}
      reveal={null}
      rowHeight={28}
    />
  ),
};
