import type { Meta, StoryObj } from "@storybook/react-vite";
import { Collapsible, CollapsibleContent } from "../../primitives/collapsible";
import { CollapsibleChevronTrigger } from "./CollapsibleChevronTrigger";

const meta = {
  title: "Layout / CollapsibleChevronTrigger",
  component: CollapsibleChevronTrigger,
} satisfies Meta;

export default meta;

export const Closed: StoryObj = {
  render: () => (
    <Collapsible>
      <CollapsibleChevronTrigger>3 findings</CollapsibleChevronTrigger>
      <CollapsibleContent>Missing cover</CollapsibleContent>
    </Collapsible>
  ),
};

export const Open: StoryObj = {
  render: () => (
    <Collapsible defaultOpen>
      <CollapsibleChevronTrigger>3 findings</CollapsibleChevronTrigger>
      <CollapsibleContent>Missing cover</CollapsibleContent>
    </Collapsible>
  ),
};
