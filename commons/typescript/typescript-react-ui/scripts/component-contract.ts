/**
 * Checks the className contract of every exported component under `src/components/` (without `primitives/`):
 * the props accept `className`, and the component carries `data-slot="<kebab-case name>"`.
 *
 * Run by `component-contract.test.ts` in `test:unit`, so the build of the package fails on a violation.
 */

import { readdirSync } from "node:fs";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";
import ts from "typescript";

const packageRoot = join(dirname(fileURLToPath(import.meta.url)), "..");

type ContractProblem = "missing className" | "missing data-slot" | "stale exception";

export interface ContractViolation {
  readonly path: string;
  readonly component: string;
  readonly problem: ContractProblem;
}

export function formatViolation(violation: ContractViolation): string {
  return `${violation.path}: ${violation.component} — ${violation.problem}`;
}

/**
 * The `data-slot` value of a component: `MetaRow` → `meta-row`, `PDFViewer` → `pdf-viewer`.
 */
export function kebabCase(name: string): string {
  return name
    .replace(/([a-z0-9])([A-Z])/g, "$1-$2")
    .replace(/([A-Z])([A-Z][a-z])/g, "$1-$2")
    .toLowerCase();
}

/**
 * Every `.tsx` under `src/components/` that may export a component: without `primitives/`, stories and tests.
 */
export function libraryComponentFiles(): string[] {
  const componentsDir = join(packageRoot, "src", "components");
  return readdirSync(componentsDir, { recursive: true, encoding: "utf8" })
    .filter((file) => file.endsWith(".tsx"))
    .filter((file) => !file.startsWith("primitives/"))
    .filter((file) => !file.endsWith(".stories.tsx") && !file.endsWith(".test.tsx"))
    .map((file) => join(componentsDir, file))
    .toSorted();
}

export function createLibraryProgram(files: readonly string[]): ts.Program {
  const configPath = join(packageRoot, "tsconfig.json");
  const config = ts.readConfigFile(configPath, (path) => ts.sys.readFile(path));
  const parsed = ts.parseJsonConfigFileContent(config.config, ts.sys, packageRoot);
  return ts.createProgram({ rootNames: files, options: { ...parsed.options, noEmit: true } });
}

/**
 * Checks every exported component of `files` and reports each exception that matches no component.
 */
export function checkComponentContract(
  program: ts.Program,
  files: readonly string[],
  root: string,
  exceptions: ReadonlyMap<string, string>,
): ContractViolation[] {
  const checker = program.getTypeChecker();
  const violations: ContractViolation[] = [];
  const seenExceptions = new Set<string>();

  for (const file of files) {
    const sourceFile = program.getSourceFile(file);
    if (sourceFile === undefined) {
      throw new Error(`${file} is missing from the TypeScript program`);
    }
    const path = relative(root, file);
    for (const component of exportedComponents(sourceFile)) {
      if (exceptions.has(component.name)) {
        seenExceptions.add(component.name);
        continue;
      }
      if (!acceptsClassName(checker, component.nameNode)) {
        violations.push({ path, component: component.name, problem: "missing className" });
      }
      if (!hasDataSlot(component.declaration, kebabCase(component.name))) {
        violations.push({ path, component: component.name, problem: "missing data-slot" });
      }
    }
  }

  for (const name of exceptions.keys()) {
    if (!seenExceptions.has(name)) {
      violations.push({ path: "scripts/component-contract-exceptions.ts", component: name, problem: "stale exception" });
    }
  }
  return violations;
}

interface ExportedComponent {
  readonly name: string;
  readonly nameNode: ts.Identifier;
  readonly declaration: ts.Node;
}

/**
 * Exported PascalCase functions and variables with a function or call initializer (`forwardRef`, `entityPropertyRenderer(...)`),
 * also through `export { local as Name }`; `SCREAMING_CASE` constants are no components.
 */
function exportedComponents(sourceFile: ts.SourceFile): ExportedComponent[] {
  const localExports = locallyExportedNames(sourceFile);
  const components: ExportedComponent[] = [];
  for (const statement of sourceFile.statements) {
    const exported = isExported(statement);
    if (ts.isFunctionDeclaration(statement) && statement.name !== undefined) {
      const name = exportedName(statement.name.text, exported, localExports);
      if (name !== undefined && isPascalCase(name)) {
        components.push({ name, nameNode: statement.name, declaration: statement });
      }
    }
    if (ts.isVariableStatement(statement)) {
      for (const declaration of statement.declarationList.declarations) {
        if (!ts.isIdentifier(declaration.name) || !isComponentInitializer(declaration.initializer)) {
          continue;
        }
        const name = exportedName(declaration.name.text, exported, localExports);
        if (name !== undefined && isPascalCase(name)) {
          components.push({ name, nameNode: declaration.name, declaration });
        }
      }
    }
  }
  return components;
}

/**
 * Local name → exported name of every `export { local as Name }` without a module specifier.
 */
function locallyExportedNames(sourceFile: ts.SourceFile): Map<string, string> {
  const names = new Map<string, string>();
  for (const statement of sourceFile.statements) {
    if (
      ts.isExportDeclaration(statement) &&
      statement.moduleSpecifier === undefined &&
      statement.exportClause !== undefined &&
      ts.isNamedExports(statement.exportClause)
    ) {
      for (const element of statement.exportClause.elements) {
        names.set((element.propertyName ?? element.name).text, element.name.text);
      }
    }
  }
  return names;
}

function exportedName(localName: string, exportedAtDeclaration: boolean, localExports: ReadonlyMap<string, string>): string | undefined {
  return exportedAtDeclaration ? localName : localExports.get(localName);
}

function isExported(statement: ts.Statement): boolean {
  return (
    ts.canHaveModifiers(statement) && (ts.getModifiers(statement) ?? []).some((modifier) => modifier.kind === ts.SyntaxKind.ExportKeyword)
  );
}

function isPascalCase(name: string): boolean {
  return /^[A-Z][A-Za-z0-9]*[a-z][A-Za-z0-9]*$/.test(name);
}

function isComponentInitializer(initializer: ts.Expression | undefined): boolean {
  return (
    initializer !== undefined &&
    (ts.isArrowFunction(initializer) || ts.isFunctionExpression(initializer) || ts.isCallExpression(initializer))
  );
}

/**
 * The first parameter of the component's call signature has a property `className`.
 */
function acceptsClassName(checker: ts.TypeChecker, nameNode: ts.Identifier): boolean {
  const symbol = checker.getSymbolAtLocation(nameNode);
  if (symbol === undefined) {
    return false;
  }
  const signatures = checker.getTypeOfSymbolAtLocation(symbol, nameNode).getCallSignatures();
  return signatures.some((signature) => {
    const props = signature.getParameters()[0];
    if (props === undefined) {
      return false;
    }
    const propsType = checker.getApparentType(checker.getTypeOfSymbolAtLocation(props, nameNode));
    return checker.getPropertyOfType(propsType, "className") !== undefined;
  });
}

/**
 * The declaration holds `data-slot="<slot>"` as JSX attribute or object property, as destructuring default
 * (`{ "data-slot": dataSlot = "<slot>" }`) or `??` fallback, both overridable by a wrapper, or `dataSlot: "<slot>"` in a
 * factory config such as `entityPropertyRenderer(...)({ dataSlot: "<slot>" })`.
 */
function hasDataSlot(declaration: ts.Node, slot: string): boolean {
  let found = false;
  const visit = (node: ts.Node): void => {
    if (found) {
      return;
    }
    if (
      ts.isJsxAttribute(node) &&
      node.name.getText() === "data-slot" &&
      node.initializer !== undefined &&
      stringValue(node.initializer) === slot
    ) {
      found = true;
      return;
    }
    if (
      ts.isPropertyAssignment(node) &&
      ["data-slot", "dataSlot"].includes(propertyName(node.name)) &&
      stringValue(node.initializer) === slot
    ) {
      found = true;
      return;
    }
    if (
      ts.isBindingElement(node) &&
      node.propertyName !== undefined &&
      propertyName(node.propertyName) === "data-slot" &&
      node.initializer !== undefined &&
      stringValue(node.initializer) === slot
    ) {
      found = true;
      return;
    }
    ts.forEachChild(node, visit);
  };
  visit(declaration);
  return found;
}

function propertyName(name: ts.PropertyName): string {
  return ts.isIdentifier(name) || ts.isStringLiteral(name) ? name.text : "";
}

function stringValue(node: ts.Node): string | undefined {
  if (ts.isStringLiteral(node) || ts.isNoSubstitutionTemplateLiteral(node)) {
    return node.text;
  }
  if (ts.isJsxExpression(node) && node.expression !== undefined) {
    return stringValue(node.expression);
  }
  if (ts.isBinaryExpression(node) && node.operatorToken.kind === ts.SyntaxKind.QuestionQuestionToken) {
    return stringValue(node.right);
  }
  return undefined;
}
