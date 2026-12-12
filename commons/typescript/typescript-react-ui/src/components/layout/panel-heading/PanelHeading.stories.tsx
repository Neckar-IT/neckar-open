/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { PanelHeading } from "./PanelHeading";

const meta = {
  title: "Layout / PanelHeading",
  component: PanelHeading,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <div className="w-80">
      <PanelHeading actions={<span className="text-xs">Focus</span>}>
        Every deploy is logged in full and deploys only changed artifacts
      </PanelHeading>
    </div>
  ),
};
