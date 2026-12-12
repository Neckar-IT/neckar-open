/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { SectionHeading } from "./SectionHeading";

const meta = {
  title: "Layout / SectionHeading",
  component: SectionHeading,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <div className="w-80">
      <SectionHeading aside="3 open" level={3}>
        Decisions
      </SectionHeading>
    </div>
  ),
};
