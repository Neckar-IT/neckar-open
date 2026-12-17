import { isNotDefined } from "@neckar-hub/typescript-utils/lang";
import { cn } from "cn";
import { createElement, type HTMLAttributes, type JSX, useId } from "react";
import ReactMarkdown, { type Components, type ExtraProps, type Options } from "react-markdown";
import rehypeRaw from "rehype-raw";
import rehypeSanitize, { defaultSchema } from "rehype-sanitize";
import remarkGfm from "remark-gfm";
import { OrNoValue } from "../no-value";

interface MarkdownTextProps {
  text: string | null | undefined;
  /**
   * Additional class name for the wrapper element; size and colour come from the place that shows the text
   */
  className?: string | undefined;
  "data-slot"?: string;
  /**
   * The fallback that is rendered for an undefined text
   */
  fallback?: React.ReactNode;
  /**
   * Remark plugins that run after GitHub Flavored Markdown, such as links for the references of an issue tracker
   */
  remarkPlugins?: Options["remarkPlugins"];
}

/** A single newline is a soft break, as in CommonMark and GitLab; no `remark-breaks`. */
const baseRemarkPlugins = [remarkGfm];

type Tag = keyof JSX.IntrinsicElements;

/** Keeps `id` and `className` of remark-rehype: footnotes and task lists need them. */
function styled(tag: Tag, classes: string) {
  return function Styled({ node: _node, className, ...props }: HTMLAttributes<HTMLElement> & ExtraProps) {
    return createElement(tag, { ...props, className: cn(classes, className) });
  };
}

/** Headings start at `h3`: the text stands below the headings of the page that shows it. */
const elements: Components = {
  h1: styled("h3", "mt-3 text-base font-semibold first:mt-0"),
  h2: styled("h4", "mt-3 text-sm font-semibold first:mt-0"),
  h3: styled("h5", "mt-3 text-sm font-medium first:mt-0"),
  h4: styled("h6", "mt-2 text-sm font-medium first:mt-0"),
  h5: styled("h6", "mt-2 text-sm font-medium first:mt-0"),
  h6: styled("h6", "mt-2 text-sm font-medium first:mt-0"),
  p: styled("p", "my-2 first:mt-0 last:mb-0"),
  ul: styled("ul", "my-2 list-disc pl-5"),
  ol: styled("ol", "my-2 list-decimal pl-5"),
  blockquote: styled("blockquote", "text-muted-foreground my-2 border-l-2 pl-3"),
  pre: styled("pre", "bg-muted my-2 overflow-x-auto rounded p-2 font-mono text-xs"),
  table: ({ node: _node, ...props }) => (
    <div className="my-2 overflow-x-auto">
      <table {...props} className="border-collapse text-left" />
    </div>
  ),
  th: styled("th", "border px-2 py-1 font-semibold"),
  td: styled("td", "border px-2 py-1 align-top"),
  a: ({ node: _node, href, children, ...props }) => {
    // rehype-sanitize removes a URL with an unsafe protocol such as `javascript:`, and `[x]()` has an empty one; such a link
    // is text. Its id or name stays as the id, as `<a id="top">` and `<a name="top">` are targets of an in-page link.
    if (href === undefined || href === "") {
      const { name } = props as { name?: string };
      return <span id={props.id ?? name}>{children}</span>;
    }
    const newTab = /^https?:/i.test(href) ? { rel: "noreferrer", target: "_blank" } : {};
    return (
      <a {...props} {...newTab} className={cn("underline underline-offset-2", props.className)} href={href}>
        {children}
      </a>
    );
  },
};

/** rehype-sanitize keeps the content of a removed element; the CSS of a `style` element would show as text. */
const sanitizeSchema = { ...defaultSchema, strip: [...(defaultSchema.strip ?? []), "style"] };

interface HastNode {
  tagName?: string;
  properties?: Record<string, unknown>;
  children?: HastNode[];
}

/** Prefixes the target of an in-page link as rehype-sanitize prefixes every `id`, so footnotes keep their links. */
function prefixFragmentLinks(prefix: string): () => (tree: HastNode) => void {
  const visit = (node: HastNode): void => {
    const href = node.properties?.["href"];
    if (node.tagName === "a" && typeof href === "string" && href.length > 1 && href.startsWith("#")) {
      node.properties = { ...node.properties, href: `#${prefix}${href.slice(1)}` };
    }
    node.children?.forEach(visit);
  };
  return () => visit;
}

/**
 * Markdown as elements: CommonMark with GitHub Flavored Markdown and the HTML elements GitHub allows, such as a list in a
 * table cell. Every other tag, attribute and URL protocol is removed, so a text from an agent or an issue runs no script.
 */
export function MarkdownText({
  text,
  className,
  fallback,
  remarkPlugins,
  "data-slot": dataSlot = "markdown-text",
}: MarkdownTextProps): React.ReactElement {
  // rehype-sanitize prefixes every id, so the footnotes of two texts and an id of the HTML match no other id of the page.
  const idPrefix = `${useId()}-`;
  if (isNotDefined(text)) {
    return <OrNoValue data-slot={dataSlot} className={className} fallback={fallback} />;
  }

  return (
    <div
      data-slot={dataSlot}
      className={cn(
        "[&_:not(pre)>code]:bg-muted min-w-0 break-words [&_.task-list-item]:list-none [&_:not(pre)>code]:rounded [&_:not(pre)>code]:px-1 [&_:not(pre)>code]:text-[0.9em] [&_code]:font-mono",
        className,
      )}
    >
      <ReactMarkdown
        components={elements}
        rehypePlugins={[rehypeRaw, [rehypeSanitize, { ...sanitizeSchema, clobberPrefix: idPrefix }], prefixFragmentLinks(idPrefix)]}
        remarkPlugins={[...baseRemarkPlugins, ...(remarkPlugins ?? [])]}
        remarkRehypeOptions={{ clobberPrefix: "" }}
      >
        {text}
      </ReactMarkdown>
    </div>
  );
}
