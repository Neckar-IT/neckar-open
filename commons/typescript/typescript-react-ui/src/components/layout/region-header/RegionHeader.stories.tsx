/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { RegionHeader } from "./RegionHeader";

const meta = {
  title: "Layout / RegionHeader",
  component: RegionHeader,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <div className="w-80 border">
      <RegionHeader
        actions={<span className="text-xs">21</span>}
        addition={<span className="text-xs">agent.4</span>}
        figures="5/21 done · 15 open"
        title="agent.4"
      />
    </div>
  ),
};
