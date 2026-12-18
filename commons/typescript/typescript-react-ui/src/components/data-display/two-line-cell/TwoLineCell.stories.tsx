import type { Meta, StoryObj } from "@storybook/react-vite";
import { TwoLineCell } from "./TwoLineCell";

const meta = {
  title: "Data display / TwoLineCell",
  component: TwoLineCell,
} satisfies Meta;

export default meta;

export const TwoLines: StoryObj = {
  render: () => <TwoLineCell primary="typescript-react-ui" secondary="internal/open/commons/typescript/typescript-react-ui" />,
};

export const OneLine: StoryObj = {
  render: () => <TwoLineCell primary="typescript-react-ui" />,
};

export const TruncatedInNarrowContainer: StoryObj = {
  render: () => (
    <div className="w-40 border">
      <TwoLineCell
        primary="A primary line that is much longer than the container"
        secondary="A secondary line that is much longer than the container"
      />
    </div>
  ),
};
