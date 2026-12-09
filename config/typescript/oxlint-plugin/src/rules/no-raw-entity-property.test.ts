import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { beforeAll, describe, expect, it } from "vitest";

interface OxlintDiagnostic {
  message: string;
  code?: string;
  filename?: string;
  labels?: ReadonlyArray<{ span: { offset: number; length: number } }>;
}

interface Fixture {
  readonly name: string;
  /** Linted as a `.tsx` file below an import from `generated/open-api`, unless `withoutEntityImport` is set. */
  readonly source: string;
  readonly withoutEntityImport?: boolean;
  /** Defaults to `.tsx`. */
  readonly fileSuffix?: string;
}

interface ViolationFixture extends Fixture {
  /** The source text of each reported node — a bare count would not notice the rule blaming the wrong expression. */
  readonly reportedReads: ReadonlyArray<string>;
}

const PLUGIN_ENTRY = resolve(import.meta.dirname, "../index.mjs");
const RULE_CODE = "neckar(no-raw-entity-property)";
const MESSAGE =
  "Render this entity property through its entity property renderer (<Entity><Property>, <Entity>DisplayName, <Entity><SubPage>Title) instead of reading the field here.";
const ENTITY_IMPORT = `import type { Book } from "@/build/generated/open-api/model";\n`;

function fileContent({ source, withoutEntityImport }: Fixture): string {
  return withoutEntityImport === true ? source : ENTITY_IMPORT + source;
}

function slug(name: string): string {
  return name.replace(/[^a-zA-Z0-9]+/g, "-");
}

/** The source text of every reported node, sorted because oxlint does not emit the diagnostics of one file in source order. */
function reportedReadsOf(diagnostics: Map<string, OxlintDiagnostic[]>, fixture: Fixture): string[] {
  const found = diagnostics.get(fixture.name);
  if (found === undefined) throw new Error(`Fixture '${fixture.name}' was not linted`);
  const content = fileContent(fixture);
  return found
    .map((diagnostic) => {
      expect(diagnostic.message).toBe(MESSAGE);
      const span = diagnostic.labels?.[0]?.span;
      if (span === undefined) throw new Error(`Diagnostic in '${fixture.name}' has no span`);
      return content.slice(span.offset, span.offset + span.length);
    })
    .sort();
}

/**
 * Writes each fixture to its own .tsx file under a fresh temp dir, runs oxlint
 * once against all of them, and returns a `Map<fixtureName, diagnostics>`.
 */
function lintAll(fixtures: ReadonlyArray<Fixture>): Map<string, OxlintDiagnostic[]> {
  const workDir = mkdtempSync(join(tmpdir(), "no-raw-entity-property-"));
  const configFile = join(workDir, ".oxlintrc.json");

  const fileToName = new Map<string, string>();
  const sourceFiles: string[] = [];

  for (const fixture of fixtures) {
    const filepath = join(workDir, `${slug(fixture.name)}${fixture.fileSuffix ?? ".tsx"}`);
    writeFileSync(filepath, fileContent(fixture));
    fileToName.set(filepath, fixture.name);
    sourceFiles.push(filepath);
  }

  writeFileSync(
    configFile,
    JSON.stringify({
      jsPlugins: [PLUGIN_ENTRY],
      rules: { "neckar/no-raw-entity-property": "error" },
    }),
  );

  let stdout = "";
  try {
    stdout = execFileSync("pnpm", ["exec", "oxlint", "--config", configFile, "--format=json", ...sourceFiles], {
      encoding: "utf8",
      stdio: ["ignore", "pipe", "pipe"],
    });
  } catch (err) {
    stdout = (err as { stdout?: string }).stdout ?? "";
  }

  rmSync(workDir, { recursive: true, force: true });

  const result = new Map<string, OxlintDiagnostic[]>();
  for (const name of fileToName.values()) result.set(name, []);

  if (!stdout.trim()) return result;
  const parsed = JSON.parse(stdout) as { diagnostics?: OxlintDiagnostic[] };
  for (const diag of parsed.diagnostics ?? []) {
    if (diag.code !== RULE_CODE) continue;
    const name = diag.filename ? fileToName.get(diag.filename) : undefined;
    if (name === undefined) continue;
    result.get(name)!.push(diag);
  }
  return result;
}

const VIOLATIONS: ReadonlyArray<ViolationFixture> = [
  { name: "interpolation of a title", source: `const s = t("k", { name: book.title });`, reportedReads: ["book.title"] },
  { name: "interpolation of a position", source: `const s = t("k", { position: washer.position });`, reportedReads: ["washer.position"] },
  { name: "interpolation through i18n.t", source: `const s = i18n.t("k", { name: book.title });`, reportedReads: ["book.title"] },
  {
    name: "null check before a translation",
    source: `const s = book.title !== null ? t("a", { name: "x" }) : t("b");`,
    reportedReads: ["book.title"],
  },
  {
    name: "null check before a translation in the alternate",
    source: `const s = book.title === null ? t("b") : t("a", { name: "x" });`,
    reportedReads: ["book.title"],
  },
  {
    name: "undefined check before a translation",
    source: `const s = undefined == book.title ? t("a", { name: "x" }) : "";`,
    reportedReads: ["book.title"],
  },
  { name: "JSX child", source: `const e = <span>{customer.email}</span>;`, reportedReads: ["customer.email"] },
  { name: "JSX child in a fragment", source: `const e = <>{customer.email}</>;`, reportedReads: ["customer.email"] },
  { name: "optional chain as JSX child", source: `const e = <span>{book?.title}</span>;`, reportedReads: ["book?.title"] },
  { name: "non-null assertion as JSX child", source: `const e = <span>{book.title!}</span>;`, reportedReads: ["book.title"] },
  { name: "nullish fallback as JSX child", source: `const e = <span>{book.title ?? "–"}</span>;`, reportedReads: ["book.title"] },
  {
    name: "both sides of a logical expression",
    source: `const e = <span>{book.subtitle || book.title}</span>;`,
    reportedReads: ["book.subtitle", "book.title"],
  },
  { name: "right side of && as JSX child", source: `const e = <span>{book.archived && book.title}</span>;`, reportedReads: ["book.title"] },
  { name: "template literal as JSX child", source: "const e = <span>{`${book.title} (${book.year})`}</span>;", reportedReads: ["book.title", "book.year"] },
  { name: "alt attribute", source: `const e = <Image alt={electricalComponentType.title} />;`, reportedReads: ["electricalComponentType.title"] },
  { name: "aria-label attribute", source: `const e = <button aria-label={book.title} />;`, reportedReads: ["book.title"] },
  { name: "title attribute", source: `const e = <span title={book.title} />;`, reportedReads: ["book.title"] },
  {
    name: "JSX child in a switch case of its message variant",
    source: `function details(reason) { switch (reason.type) { case "Timeout": return <span>{reason.slotName}</span>; default: return null; } }`,
    reportedReads: ["reason.slotName"],
  },
  {
    name: "interpolation in a switch over another object",
    source: `function text(book, mode) { switch (mode.type) { case "a": return t("k", { name: book.title }); default: return ""; } }`,
    reportedReads: ["book.title"],
  },
  { name: "nested member read", source: `const e = <span>{book.author.name}</span>;`, reportedReads: ["book.author.name"] },
  {
    name: "both branches of a conditional as JSX child",
    source: `const e = <span>{book.archived ? book.subtitle : book.title}</span>;`,
    reportedReads: ["book.subtitle", "book.title"],
  },
  {
    name: "conditional as interpolation value",
    source: `const s = t("k", { startedAt: room.startedAt === null ? room.meetingId : format(room.startedAt) });`,
    reportedReads: ["room.meetingId"],
  },
  { name: "type assertion as JSX child", source: `const e = <span>{book.title as string}</span>;`, reportedReads: ["book.title"] },
  { name: "satisfies as JSX child", source: `const e = <span>{book.title satisfies string}</span>;`, reportedReads: ["book.title"] },
  {
    name: "combined null and undefined check before a translation",
    source: `const s = book.title === undefined || book.title === null ? t("a", { name: "x" }) : t("b");`,
    reportedReads: ["book.title", "book.title"],
  },
  { name: "field of a nested prop as JSX child", source: `const e = <span>{props.book.title}</span>;`, reportedReads: ["props.book.title"] },
  { name: "field of an error as JSX child", source: `const e = <span>{error.message}</span>;`, reportedReads: ["error.message"] },
  {
    name: "chained string concatenation as JSX child",
    source: `const e = <span>{"a" + book.title + book.subtitle}</span>;`,
    reportedReads: ["book.subtitle", "book.title"],
  },
  { name: "null check before a translation with an options variable", source: `const s = book.title === null ? t("k", options) : "";`, reportedReads: ["book.title"] },
  {
    name: "null check before a translation with a computed key named count",
    source: `const s = book.title === null ? t("a", { [count]: 2 }) : t("b");`,
    reportedReads: ["book.title"],
  },
  { name: "interpolation under a computed key", source: `const s = t("k", { [key]: book.title });`, reportedReads: ["book.title"] },
  { name: "string concatenation as JSX child", source: `const e = <span>{"Zug " + turn.number}</span>;`, reportedReads: ["turn.number"] },
  {
    name: "null check inside && before a translation",
    source: `const s = book.title !== null && visible ? t("a", { name: "x" }) : "";`,
    reportedReads: ["book.title"],
  },
  {
    name: "interpolation in a callback inside a switch case of its message variant",
    source: `function text(note) { switch (note.type) { case "a": return note.items.map((item) => t("k", { limit: note.limit })); default: return []; } }`,
    reportedReads: ["note.limit"],
  },
  {
    name: "interpolation in a switch over a field other than type",
    source: `function text(book) { switch (book.status) { case "a": return t("k", { name: book.title }); default: return ""; } }`,
    reportedReads: ["book.title"],
  },
];

const NON_VIOLATIONS: ReadonlyArray<Fixture> = [
  { name: "count as interpolation value", source: `const s = t("k", { count: transcript.participantCount });` },
  { name: "field of a server error response", source: `const s = t("k", { maximum: response.maximum });` },
  { name: "field of a Zod issue", source: `const s = t("zod:errors.invalid_format.startsWith", { startsWith: issue.pattern });` },
  { name: "field of an error", source: `const s = t("k", { status: error.status });` },
  { name: "field of a rejection", source: `const s = t("k", { maxGames: rejection.maxGames });` },
  {
    name: "defaultValue of an enum label",
    source: `const s = t(enumTranslationKeys(book.status, "BookStatus"), { defaultValue: book.status });`,
  },
  {
    name: "payload of a message variant in its switch case",
    source: `function text(note) { switch (note.type) { case "runs-cut": return t("k", { limit: note.limit }); default: throw new Error(); } }`,
  },
  { name: "spread into the options", source: `const s = t("k", { ...scanRun.counts });` },
  { name: "literal interpolation value", source: `const s = t("k", { name: "fest" });` },
  { name: "call of a function named other than t", source: `const s = format("k", { name: book.title });` },
  {
    name: "render callback of entityPropertyRenderer",
    source: `export const BookTitle = entityPropertyRenderer("book")<Book>({ render: ({ entity }) => entity.title });`,
  },
  {
    name: "JSX inside the render callback of entityPropertyRenderer",
    source: `export const BookTitle = entityPropertyRenderer("book")<Book>({ render: ({ entity }) => <span title={entity.title}>{entity.title}</span> });`,
  },
  { name: "direct read of props", source: `const e = <div>{props.label}</div>;` },
  { name: "direct read of i18n", source: `const e = <span>{i18n.language}</span>;` },
  { name: "label of a form field", source: `const e = <label>{field.label}</label>;` },
  { name: "length of a list", source: `const e = <span>{books.length}</span>;` },
  { name: "children of an object", source: `const e = <div>{node.children}</div>;` },
  { name: "computed access", source: `const e = <span>{book[property]}</span>;` },
  { name: "key attribute", source: `const e = <li key={book.id} />;` },
  { name: "to attribute", source: `const e = <Link to={paths.book(book.id)} />;` },
  { name: "params attribute", source: `const e = <Link params={{ bookId: book.id }} />;` },
  { name: "className attribute", source: `const e = <span className={styles.title} />;` },
  { name: "member call as JSX child", source: `const e = <span>{book.title.toUpperCase()}</span>;` },
  {
    name: "null check choosing between two fixed texts",
    source: `const s = author.contactAddress == null ? t("authors.contactAddress.actions.capture") : t("common.edit");`,
  },
  { name: "null check of an error field before a translation", source: `const s = error.detail === null ? t("a", { status: error.status }) : t("b");` },
  { name: "null check choosing between a count text and a fixed text", source: `const s = book.title === null ? t("a", { count: 2 }) : t("b");` },
  { name: "null check choosing between a default text and a fixed text", source: `const s = book.title === null ? t("a", "Standard") : t("b");` },
  { name: "sum of a field and a number as interpolation value", source: `const s = t("k", { number: turn.player + 1 });` },
  { name: "left side of && as JSX child", source: `const e = <div>{room.leaked && <Badge />}</div>;` },
  { name: "null check before something other than a translation", source: `const e = book.title !== null ? <BookTitle book={book} /> : null;` },
  { name: "JSX child in a file without an entity import", source: `const e = <span>{book.title}</span>;`, withoutEntityImport: true },
  { name: "JSX child in a test file", source: `const e = <span>{book.title}</span>;`, fileSuffix: ".test.tsx" },
  { name: "JSX child in a story", source: `const e = <span>{book.title}</span>;`, fileSuffix: ".stories.tsx" },
  { name: "JSX child in a spec file", source: `const e = <span>{book.title}</span>;`, fileSuffix: ".spec.tsx" },
  { name: "conditional between fixed texts as JSX child", source: `const e = <span>{book.archived ? "archiviert" : "aktiv"}</span>;` },
  { name: "interpolation in a file without an entity import", source: `const s = t("k", { name: post.title });`, withoutEntityImport: true },
];

/**
 * Linted alongside the non-violations: an oxlint run that never loaded the plugin
 * reports nothing, and every "accepts …" case would pass without the rule existing.
 */
const CANARY: ViolationFixture = {
  name: "canary — proves the rule ran over this batch",
  source: `const canary = <span>{book.title}</span>;`,
  reportedReads: ["book.title"],
};

describe("no-raw-entity-property", () => {
  describe("violations", () => {
    let diagnostics: Map<string, OxlintDiagnostic[]>;

    beforeAll(() => {
      diagnostics = lintAll(VIOLATIONS);
    });

    it.each(VIOLATIONS)("flags $name", (fixture) => {
      expect(reportedReadsOf(diagnostics, fixture)).toEqual([...fixture.reportedReads].sort());
    });
  });

  describe("non-violations", () => {
    let diagnostics: Map<string, OxlintDiagnostic[]>;

    beforeAll(() => {
      diagnostics = lintAll([...NON_VIOLATIONS, CANARY]);
    });

    it(`flags the ${CANARY.name}`, () => {
      expect(reportedReadsOf(diagnostics, CANARY)).toEqual([...CANARY.reportedReads]);
    });

    it.each(NON_VIOLATIONS)("accepts $name", (fixture) => {
      expect(reportedReadsOf(diagnostics, fixture)).toEqual([]);
    });
  });
});
