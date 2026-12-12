/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { InlineTextEdit } from "./InlineTextEdit";

const meta = {
  title: "Inputs / InlineTextEdit",
  component: InlineTextEdit,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => {
    const [goal, setGoal] = useState<string | null>("Every deploy is logged");
    const [note, setNote] = useState<string | null>(null);
    return (
      <div className="flex w-80 flex-col gap-4">
        <InlineTextEdit display={goal ?? "-"} label="Goal" onSave={setGoal} singleLine={true} text={goal} />
        <InlineTextEdit display={note ?? "-"} label="Note" onSave={setNote} text={note} />
      </div>
    );
  },
};
