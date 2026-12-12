/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { fn } from "storybook/test";
import { RemovableBadge } from "./RemovableBadge";

const meta = {
  title: "Data display / RemovableBadge",
  component: RemovableBadge,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <ul className="flex gap-1">
      <li>
        <RemovableBadge onRemove={fn()} removeLabel="Remove label ci">
          ci
        </RemovableBadge>
      </li>
      <li>
        <RemovableBadge removeLabel="Remove label backend">backend</RemovableBadge>
      </li>
    </ul>
  ),
};
