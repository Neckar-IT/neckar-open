/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { ColorDot } from "./ColorDot";

const meta = {
  title: "Data display / ColorDot",
  component: ColorDot,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <div className="flex items-center gap-3">
      <ColorDot color="#7b97f2" />
      <ColorDot color="#e5867e" shape="square" />
      <ColorDot color="#5fd49e" pulsing={true} size="xs" />
      <ColorDot color="#ffb547" size="md" />
    </div>
  ),
};
