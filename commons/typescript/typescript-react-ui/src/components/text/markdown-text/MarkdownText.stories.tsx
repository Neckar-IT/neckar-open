/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { MarkdownText } from "./MarkdownText";

const meta = {
  title: "Text / MarkdownText",
  component: MarkdownText,
} satisfies Meta;

export default meta;

/**
 * Stories
 */

export const MarkdownTextStory: StoryObj<typeof MarkdownText> = {
  name: "Markdown Text",
  args: {
    text: [
      "### Use Cases",
      "",
      "| Use Case | Ergebnis |",
      "|---|---|",
      "| Branch wechseln | Claim auf `GL-8786` |",
      "",
      "- [x] Hook angelegt",
      "- [ ] Tests",
      "",
      "```bash",
      "nit-objectives claim GL-8786",
      "```",
    ].join("\n"),
  },
};
