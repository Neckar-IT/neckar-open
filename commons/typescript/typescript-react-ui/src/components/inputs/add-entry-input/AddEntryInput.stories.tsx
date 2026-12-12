/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { fn } from "storybook/test";
import { AddEntryInput } from "./AddEntryInput";
import { AddEntryPairInput } from "./AddEntryPairInput";

const meta = {
  title: "Inputs / AddEntryInput",
  component: AddEntryInput,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => (
    <div className="flex w-80 flex-col gap-4">
      <AddEntryInput onSubmit={fn()} placeholder="New label" suggestions={["backend", "ci", "decision"]} />
      <AddEntryPairInput firstLabel="Name" onCancel={fn()} onSubmit={() => null} secondLabel="Value" />
    </div>
  ),
};
