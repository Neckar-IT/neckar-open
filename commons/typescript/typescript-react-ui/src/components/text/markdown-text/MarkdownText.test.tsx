/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { MarkdownText } from "./MarkdownText";

/**
 * Tests
 */

describe("MarkdownText", () => {
  it("starts the headings of the text at h3", () => {
    render(<MarkdownText text={"# Ziel\n\n### Use Cases"} />);

    expect(screen.getByRole("heading", { name: "Ziel" }).tagName).toBe("H3");
    expect(screen.getByRole("heading", { name: "Use Cases" }).tagName).toBe("H5");
  });

  it("opens an external link in a new tab", () => {
    render(<MarkdownText text={"[Board](https://objectives.neckar.it)"} />);

    const external = screen.getByRole("link", { name: "Board" });
    expect(external).toHaveAttribute("target", "_blank");
    expect(external).toHaveAttribute("rel", "noreferrer");
  });

  it("shows a link with an unsafe protocol or an empty URL as text", () => {
    const { container } = render(<MarkdownText text={"[klick](javascript:alert(1)) und [leer]()"} />);

    expect(container.querySelector("a")).toBeNull();
    expect(screen.getByText("klick").tagName).toBe("SPAN");
    expect(screen.getByText("leer").tagName).toBe("SPAN");
  });

  it("links a footnote reference to its footnote and back within the page, apart from the footnotes of a second text", () => {
    const { container } = render(
      <>
        <MarkdownText text={"Text[^1]\n\n[^1]: Quelle"} />
        <MarkdownText text={"Notiz[^1]\n\n[^1]: Andere Quelle"} />
      </>,
    );

    const ids = [...container.querySelectorAll("[id]")].map((element) => element.id);
    expect(new Set(ids).size).toBe(ids.length);
    const references = container.querySelectorAll("[aria-describedby]");
    expect(references).toHaveLength(2);
    references.forEach((reference) => {
      expect(container.querySelectorAll(`[id="${reference.getAttribute("aria-describedby")}"]`)).toHaveLength(1);
    });
    const anchors = [...container.querySelectorAll("a")];
    expect(anchors.length).toBeGreaterThanOrEqual(4);
    anchors.forEach((anchor) => {
      const target = anchor.getAttribute("href")?.slice(1) ?? "";
      expect(container.querySelectorAll(`[id="${target}"]`), anchor.outerHTML).toHaveLength(1);
      expect(anchor).not.toHaveAttribute("target");
    });
  });

  it("shows a list and a line break of HTML in a table cell", () => {
    const { container } = render(
      <MarkdownText text={"| Element | Status |\n|---|---|\n| Hook | <ul><li>Code</li><li>Tests</li></ul> |\n| Doku | eins<br>zwei |"} />,
    );

    const cells = container.querySelectorAll("td");
    expect(cells[1]?.querySelectorAll("ul > li")).toHaveLength(2);
    expect(cells[3]?.querySelector("br")).not.toBeNull();
  });

  it("shows details with a summary and keyboard keys of HTML", () => {
    const { container } = render(<MarkdownText text={"<details><summary>Log</summary>\n\nZeile\n\n</details>\n\n<kbd>Enter</kbd>"} />);

    expect(container.querySelector("details > summary")).toHaveTextContent("Log");
    expect(container.querySelector("kbd")).toHaveTextContent("Enter");
  });

  it("removes scripts, frames, forms, event handlers, styles and javascript links of HTML", () => {
    const { container } = render(
      <MarkdownText
        text={
          '<script>alert(1)</script>\n\n<style>p { color: blue }</style>\n\n<iframe src="https://example.org"></iframe>\n\n<form><input type="text"></form>\n\n' +
          '<img src="x" onerror="alert(1)"> <a href="javascript:alert(1)">klick</a> <span style="color: red" onclick="alert(1)">rot</span>'
        }
      />,
    );

    expect(container.querySelector("script, style, iframe, form, input[type=text]")).toBeNull();
    expect(container.textContent).not.toContain("color: blue");
    expect(container.querySelector("img")).not.toBeNull();
    expect(container.querySelector("[style], [onclick], [onerror]")).toBeNull();
    expect(container.querySelector('[href^="javascript"]')).toBeNull();
    expect(screen.getByText("klick")).toBeInTheDocument();
    expect(screen.getByText("rot")).toBeInTheDocument();
  });

  it("prefixes an id of HTML per text, so it matches no element of the page", () => {
    render(<MarkdownText text={'<p id="root">Text</p>\n\n<a href="#root">Anfang</a> <a href="#">oben</a>'} />);

    const paragraph = screen.getByText("Text");
    expect(paragraph.id).not.toBe("root");
    expect(screen.getByRole("link", { name: "Anfang" })).toHaveAttribute("href", `#${paragraph.id}`);
    expect(screen.getByRole("link", { name: "oben" })).toHaveAttribute("href", "#");
  });

  it.each(['<a id="top"></a>', '<a name="top"></a>'])("keeps the anchor %s as the target of an in-page link", (anchor) => {
    const { container } = render(<MarkdownText text={`${anchor}\n\n[Anfang](#top)`} />);

    const target = screen.getByRole("link", { name: "Anfang" }).getAttribute("href")?.slice(1) ?? "";
    expect(container.querySelectorAll(`[id="${target}"]`)).toHaveLength(1);
  });

  it("runs the given remark plugins", () => {
    const shout = () => (tree: { children: { type: string; children?: { type: string; value?: string }[] }[] }) => {
      tree.children.forEach((child) => child.children?.forEach((leaf) => (leaf.value = leaf.value?.toUpperCase())));
    };
    render(<MarkdownText remarkPlugins={[shout]} text={"leise"} />);

    expect(screen.getByText("LEISE")).toBeInTheDocument();
  });

  it("keeps the classes of a task list through the sanitizer", () => {
    const { container } = render(<MarkdownText text={"- [x] erledigt"} />);

    expect(container.querySelector("ul.contains-task-list > li.task-list-item > input[type=checkbox][disabled]")).not.toBeNull();
  });

  it("joins two lines without a blank line into one paragraph", () => {
    const { container } = render(<MarkdownText text={"Zeile eins\nZeile zwei"} />);

    expect(container.querySelectorAll("p")).toHaveLength(1);
    expect(container.querySelector("br")).toBeNull();
  });

  it("shows the no-value label for an undefined text", () => {
    render(<MarkdownText text={undefined} />);

    expect(screen.getByText("-")).toBeInTheDocument();
  });
});
