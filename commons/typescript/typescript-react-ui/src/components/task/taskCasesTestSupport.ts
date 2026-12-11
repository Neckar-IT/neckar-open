import { readFileSync } from "node:fs";
import path from "node:path";

/** Reads a corpus of `:internal:open:task` by its file name; the Kotlin `TaskCasesTest` reads the same file. */
export function loadTaskCases<Corpus>(fileName: string): Corpus {
  return JSON.parse(
    readFileSync(path.resolve(import.meta.dirname, "../../../../../../task/src/jvmTest/resources", fileName), "utf8"),
  ) as Corpus;
}
