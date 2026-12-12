/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { fn } from "storybook/test";
import { ExpandToggle } from "./ExpandToggle";

const meta = {
  title: "Actions / ExpandToggle",
  component: ExpandToggle,
  args: { expanded: false, label: "Expand: PLATFORM", onToggle: fn() },
  decorators: [
    (Story) => (
      <div className="flex h-7 items-center gap-1.5 text-[13px]">
        <Story />
        <span>PLATFORM</span>
      </div>
    ),
  ],
} satisfies Meta<typeof ExpandToggle>;

export default meta;

export const Collapsed: StoryObj<typeof meta> = {};

export const Expanded: StoryObj<typeof meta> = { args: { expanded: true, label: "Collapse: PLATFORM" } };
