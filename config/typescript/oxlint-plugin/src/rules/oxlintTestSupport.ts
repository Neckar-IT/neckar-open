import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";

export interface OxlintDiagnostic {
  message: string;
  code?: string;
  filename?: string;
  labels?: ReadonlyArray<{ span: { offset: number; length: number } }>;
}

export interface LintedFile {
  readonly name: string;
  readonly source: string;
  /** Defaults to `.ts`. */
  readonly fileSuffix?: string;
}

const PLUGIN_ENTRY = resolve(import.meta.dirname, "../index.mjs");

function slug(name: string): string {
  return name.replace(/[^a-zA-Z0-9]+/g, "-");
}

/**
 * Writes each file under a fresh temp dir, runs oxlint with only the rule `neckar/<rule>`
 * once against all of them, and returns the diagnostics of that rule per file name.
 *
 * Batching keeps the suite at one oxlint process per describe block instead of
 * one per case — the dominant cost is pnpm + oxlint startup, not the lint pass.
 */
export function lintAll(rule: string, files: ReadonlyArray<LintedFile>): Map<string, OxlintDiagnostic[]> {
  const workDir = mkdtempSync(join(tmpdir(), `${rule}-`));
  const configFile = join(workDir, ".oxlintrc.json");

  const fileToName = new Map<string, string>();
  const sourceFiles: string[] = [];

  for (const { name, source, fileSuffix } of files) {
    const filepath = join(workDir, `${slug(name)}${fileSuffix ?? ".ts"}`);
    writeFileSync(filepath, source);
    fileToName.set(filepath, name);
    sourceFiles.push(filepath);
  }

  writeFileSync(
    configFile,
    JSON.stringify({
      jsPlugins: [PLUGIN_ENTRY],
      rules: { [`neckar/${rule}`]: "error" },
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
    if (diag.code !== `neckar(${rule})`) continue;
    const name = diag.filename ? fileToName.get(diag.filename) : undefined;
    if (name === undefined) continue;
    result.get(name)!.push(diag);
  }
  return result;
}

/** The diagnostics of one file, sorted because oxlint does not emit the diagnostics of one file in source order. */
export function messagesOf(diagnostics: Map<string, OxlintDiagnostic[]>, name: string): string[] {
  const found = diagnostics.get(name);
  if (found === undefined) throw new Error(`Fixture '${name}' was not linted`);
  return found.map((diagnostic) => diagnostic.message).sort();
}
