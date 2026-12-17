import { cn } from "cn";

/** A section of a page; pass `aria-labelledby` with the id of its heading to make it a named region. */
export function PageSection({ className, ...props }: React.ComponentProps<"section">): React.ReactElement {
  return <section data-slot="page-section" className={cn("flex flex-col gap-2", className)} {...props} />;
}
