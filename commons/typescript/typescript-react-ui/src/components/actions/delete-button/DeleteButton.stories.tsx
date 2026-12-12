/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { fn } from "storybook/test";
import { DeleteButton } from "./DeleteButton";

const meta = {
  title: "Actions / DeleteButton",
  component: DeleteButton,
} satisfies Meta;

export default meta;

export const Default: StoryObj = {
  render: () => {
    const [asking, setAsking] = useState(false);
    return (
      <DeleteButton
        asking={asking}
        consequence="its children move to its parent"
        onAsking={setAsking}
        onDelete={fn()}
        subject="the objective"
      />
    );
  },
};
