/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { fn } from "storybook/test";
import { RemoveButton } from "./RemoveButton";

const meta = {
  title: "Actions / RemoveButton",
  component: RemoveButton,
  args: { label: "Remove label ci", onRemove: fn() },
} satisfies Meta<typeof RemoveButton>;

export default meta;

export const Default: StoryObj<typeof meta> = {};

export const Disabled: StoryObj<typeof meta> = { args: { disabled: true } };
