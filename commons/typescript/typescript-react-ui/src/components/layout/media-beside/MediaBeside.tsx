import { cn } from "cn";

interface MediaBesideProps {
  media: React.ReactNode;
  children: React.ReactNode;
  className?: string;
  "data-slot"?: string;
}

/**
 * Image column beside the content of one entity, such as a portrait next to its details list.
 *
 * Below the container width `@xl` the media stacks above the content; from `@xl` on it stands in a bounded column
 * left of the content.
 */
export function MediaBeside({ media, children, className, "data-slot": dataSlot = "media-beside" }: MediaBesideProps): React.ReactElement {
  return (
    <div data-slot={dataSlot} className={cn("@container", className)}>
      <div className="flex flex-col gap-6 @xl:flex-row @xl:items-start">
        <div className="w-48 @xl:w-1/4 @xl:max-w-80 @xl:min-w-48 @xl:shrink-0">{media}</div>
        <div className="min-w-0 flex-1">{children}</div>
      </div>
    </div>
  );
}
