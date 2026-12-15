/**
 * Imports
 */

import type { Decorator, Meta, StoryObj } from "@storybook/react-vite";
import { MiddleTruncate } from "./MiddleTruncate";

/** A flex row of 80 px, the narrow header of a column. */
const NarrowRow: Decorator = (Story) => (
  <div className="flex w-20">
    <Story />
  </div>
);

const meta = {
  title: "Text / MiddleTruncate",
  component: MiddleTruncate,
  args: { text: "neckar-hub.agent.3", className: "font-mono text-xs" },
} satisfies Meta<typeof MiddleTruncate>;

export default meta;

export const Cut: StoryObj<typeof meta> = { decorators: [NarrowRow] };

export const Fits: StoryObj<typeof meta> = { args: { text: "agent.3" }, decorators: [NarrowRow] };

/** The line shrinks next to a counter that keeps its width. */
export const InFlexRow: StoryObj<typeof meta> = {
  args: { text: "agents-tracking-rework" },
  decorators: [
    (Story) => (
      <div className="flex w-32 items-center gap-2">
        <Story />
        <span className="shrink-0 text-xs">12</span>
      </div>
    ),
  ],
};
