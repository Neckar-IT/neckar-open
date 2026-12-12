/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { fn } from "storybook/test";
import { AddEntryButton } from "./AddEntryButton";

const meta = {
  title: "Actions / AddEntryButton",
  component: AddEntryButton,
  args: { label: "Add a label", onAdd: fn() },
} satisfies Meta<typeof AddEntryButton>;

export default meta;

export const Default: StoryObj<typeof meta> = {};

export const Disabled: StoryObj<typeof meta> = { args: { disabled: true } };
