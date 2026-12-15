/**
 * Imports
 */

import type { Meta, StoryObj } from "@storybook/react-vite";
import { MediaBeside as MediaBesideComponent } from "./MediaBeside";

const meta = {
  title: "Layout / MediaBeside",
  component: MediaBesideComponent,
} satisfies Meta;

export default meta;

export const MediaBeside: StoryObj = {
  render: () => {
    return (
      <MediaBesideComponent
        media={<div className="bg-muted aspect-square w-full rounded-md" role="img" aria-label="Portrait placeholder" />}
      >
        <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
          <dt className="text-muted-foreground">Name</dt>
          <dd>Ada Lovelace</dd>
          <dt className="text-muted-foreground">Born</dt>
          <dd>1815-12-10</dd>
          <dt className="text-muted-foreground">Nationality</dt>
          <dd>British</dd>
        </dl>
      </MediaBesideComponent>
    );
  },
};
