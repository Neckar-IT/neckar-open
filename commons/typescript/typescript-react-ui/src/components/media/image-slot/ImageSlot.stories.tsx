import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { ImageSlot } from "./ImageSlot";

const meta = {
  title: "Media / ImageSlot",
  component: ImageSlot,
} satisfies Meta;

export default meta;

/**
 * Args
 */
interface Args {
  disabled: boolean;
  disabledDeletion: boolean;
  maximumSizeMb: number;
}

export const ImageSlotStory: StoryObj<Args> = {
  name: "Image Slot",
  args: {
    disabled: false,
    disabledDeletion: false,
    maximumSizeMb: 10,
  },
  render: (args: Args) => {
    const [imageUrl, setImageUrl] = useState<string | undefined>(undefined);

    return (
      <ImageSlot
        className="h-64 w-64"
        imageUrl={imageUrl}
        thumbnailUrl={imageUrl}
        alt="Portrait"
        maximumSize={args.maximumSizeMb * 1024 * 1024}
        accept={["image/jpeg", "image/png", "image/webp"]}
        onUpload={async (file) => {
          await new Promise((resolve) => setTimeout(resolve, 800));
          setImageUrl(URL.createObjectURL(file));
        }}
        onRemove={() => setImageUrl(undefined)}
        disabled={args.disabled}
        disabledDeletion={args.disabledDeletion}
      />
    );
  },
};

/** An image of the given size with a marker in its top right corner, which shows whether a control covers the corner. */
function cornerMarkedImage(width: number, height: number): string {
  const marker = Math.min(width, height) / 4;
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}">` +
    `<rect width="${width}" height="${height}" fill="#3b82f6"/>` +
    `<rect x="${width - marker}" width="${marker}" height="${marker}" fill="#ef4444"/>` +
    `</svg>`;
  return `data:image/svg+xml,${encodeURIComponent(svg)}`;
}

export const ImageSlotAspectRatiosStory: StoryObj = {
  name: "Image Slot Aspect Ratios",
  render: () => (
    <div className="flex gap-8">
      {[
        { alt: "Landscape 5:2", url: cornerMarkedImage(250, 100) },
        { alt: "Portrait 1:2", url: cornerMarkedImage(100, 200) },
        { alt: "Square", url: cornerMarkedImage(200, 200) },
      ].map(({ alt, url }) => (
        <ImageSlot
          key={alt}
          className="h-64 w-64"
          imageUrl={url}
          alt={alt}
          accept={["image/svg+xml"]}
          onUpload={() => undefined}
          onRemove={() => undefined}
        />
      ))}
    </div>
  ),
};

export const ImageSlotNarrowStory: StoryObj = {
  name: "Image Slot Narrow",
  render: () => (
    <ImageSlot
      className="h-48 w-28"
      imageUrl={cornerMarkedImage(100, 200)}
      alt="Portrait 1:2"
      accept={["image/svg+xml"]}
      onUpload={() => undefined}
      onRemove={() => undefined}
    />
  ),
};
