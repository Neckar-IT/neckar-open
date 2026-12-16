/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { TooltipProvider } from "../../primitives/tooltip";
import { OverflowTooltip } from "./OverflowTooltip";

const Goal = "Jeder Dienst läuft aus dem Repository provisioniert, gesichert und beobachtet auf der eigenen Infrastruktur";

const meta = {
  title: "Overlays / OverflowTooltip",
  component: OverflowTooltip,
  args: { content: Goal, children: <span className="block truncate">{Goal}</span> },
  decorators: [
    (Story) => (
      <TooltipProvider>
        <div className="flex w-64 text-[13px]">
          <Story />
        </div>
      </TooltipProvider>
    ),
  ],
} satisfies Meta<typeof OverflowTooltip>;

export default meta;

export const Cut: StoryObj<typeof meta> = {};

export const Fits: StoryObj<typeof meta> = { args: { content: "PLATFORM", children: <span className="block truncate">PLATFORM</span> } };

export const ClampedToTwoLines: StoryObj<typeof meta> = {
  args: { children: <span className="line-clamp-2">{Goal}</span> },
};
