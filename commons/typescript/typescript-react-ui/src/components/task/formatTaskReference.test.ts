import type { TaskReference } from "@neckar-hub/typescript-utils/openapi-types";
import { describe, expect, it } from "vitest";
import { formatTaskReference } from "./formatTaskReference";
import { loadTaskCases } from "./taskCasesTestSupport";

interface Corpus {
  cases: { reference: TaskReference; line: string }[];
}

const corpus = loadTaskCases<Corpus>("TaskReference.cases.json");

describe("formatTaskReference", () => {
  it.each(corpus.cases)("writes $line", (testCase) => {
    expect(formatTaskReference(testCase.reference)).toBe(testCase.line);
  });
});
