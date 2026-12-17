import ts from "typescript";
import { describe, expect, it } from "vitest";
import { checkComponentContract, createLibraryProgram, formatViolation, kebabCase, libraryComponentFiles } from "./component-contract";
import { COMPONENT_CONTRACT_EXCEPTIONS } from "./component-contract-exceptions";

const FIXTURE_ROOT = "/fixture-root";

function checkFixtures(files: Record<string, string>, exceptions: ReadonlyMap<string, string> = new Map()): string[] {
  const options: ts.CompilerOptions = { jsx: ts.JsxEmit.Preserve, strict: true, noEmit: true, noLib: true, types: [] };
  const paths = Object.keys(files).map((file) => `${FIXTURE_ROOT}/${file}`);
  const host = ts.createCompilerHost(options);
  host.fileExists = (path) => paths.includes(path);
  host.readFile = (path) => files[path.slice(FIXTURE_ROOT.length + 1)];
  host.getSourceFile = (path, languageVersion) => {
    const text = host.readFile(path);
    return text === undefined ? undefined : ts.createSourceFile(path, text, languageVersion, true, ts.ScriptKind.TSX);
  };
  const program = ts.createProgram({ rootNames: paths, options, host });
  return checkComponentContract(program, paths, FIXTURE_ROOT, exceptions).map(formatViolation);
}

describe("component contract", () => {
  it("holds for every exported component under src/components", () => {
    const files = libraryComponentFiles();
    const program = createLibraryProgram(files);
    const violations = checkComponentContract(program, files, `${import.meta.dirname}/..`, COMPONENT_CONTRACT_EXCEPTIONS).map(
      formatViolation,
    );
    expect(violations.join("\n")).toBe("");
  }, 120_000);

  it("reports a component without className", () => {
    expect(
      checkFixtures({
        "fixture/Foo.tsx": `export function Foo(props: { label: string }) { return <div data-slot="foo">{props.label}</div>; }`,
      }),
    ).toEqual(["fixture/Foo.tsx: Foo — missing className"]);
  });

  it("reports a component without data-slot", () => {
    expect(
      checkFixtures({
        "fixture/Foo.tsx": `export function Foo(props: { className?: string }) { return <div className={props.className} />; }`,
      }),
    ).toEqual(["fixture/Foo.tsx: Foo — missing data-slot"]);
  });

  it("reports an exported const component like an exported function", () => {
    expect(
      checkFixtures({
        "fixture/Foo.tsx": `export const Foo = (props: { label: string }) => <div>{props.label}</div>;`,
      }),
    ).toEqual(["fixture/Foo.tsx: Foo — missing className", "fixture/Foo.tsx: Foo — missing data-slot"]);
  });

  it("reports a component exported by an export clause", () => {
    expect(
      checkFixtures({
        "fixture/Foo.tsx": `const Foo = (props: { className?: string }) => <div className={props.className} />;\nexport { Foo };`,
        "fixture/Bar.tsx": `const Local = () => <div data-slot="foo-bar" />;\nexport { Local as FooBar };`,
        "fixture/Baz.tsx": `const Local = () => <div />;\nexport { Local as Other } from "./Foo";`,
        "fixture/Qux.tsx": `function Qux(props: { label: string }) { return <div data-slot="qux">{props.label}</div>; }\nexport { Qux };`,
      }),
    ).toEqual([
      "fixture/Foo.tsx: Foo — missing data-slot",
      "fixture/Bar.tsx: FooBar — missing className",
      "fixture/Qux.tsx: Qux — missing className",
    ]);
  });

  it("reports a data-slot that differs from the kebab-case name", () => {
    expect(
      checkFixtures({ "fixture/FooBar.tsx": `export function FooBar(props: { className?: string }) { return <div data-slot="foo" />; }` }),
    ).toEqual(["fixture/FooBar.tsx: FooBar — missing data-slot"]);
  });

  it("accepts the data-slot as overridable default, as fallback and in a factory config", () => {
    expect(
      checkFixtures({
        "fixture/Foo.tsx": `export function Foo({ className, "data-slot": dataSlot = "foo" }: { className?: string; "data-slot"?: string }) { return <div data-slot={dataSlot} className={className} />; }`,
        "fixture/Baz.tsx": `export function Baz(props: { className?: string; "data-slot"?: string }) { return <div data-slot={props["data-slot"] ?? "baz"} />; }`,
        "fixture/BarTitle.tsx": [
          `declare function renderer(config: { dataSlot: string }): (props: { className?: string }) => null;`,
          `export const BarTitle = renderer({ dataSlot: "bar-title" });`,
        ].join("\n"),
      }),
    ).toEqual([]);
  });

  it("skips an excepted component and reports an exception without a component", () => {
    const exceptions = new Map([
      ["Foo", "context provider"],
      ["Gone", "removed component"],
    ]);
    expect(
      checkFixtures({ "fixture/Foo.tsx": `export function Foo(props: { children: string }) { return props.children; }` }, exceptions),
    ).toEqual(["scripts/component-contract-exceptions.ts: Gone — stale exception"]);
  });

  it("ignores SCREAMING_CASE constants and non-exported functions", () => {
    expect(checkFixtures({ "fixture/Foo.tsx": `export const FOO_SLOT = String("foo");\nfunction Inner() { return <div />; }` })).toEqual(
      [],
    );
  });
});

describe("kebabCase", () => {
  it("separates words and acronyms", () => {
    expect(kebabCase("MetaRow")).toBe("meta-row");
    expect(kebabCase("TextInputFormField")).toBe("text-input-form-field");
    expect(kebabCase("CentsPerKWhOutput")).toBe("cents-per-k-wh-output");
    expect(kebabCase("EMail")).toBe("e-mail");
  });
});
