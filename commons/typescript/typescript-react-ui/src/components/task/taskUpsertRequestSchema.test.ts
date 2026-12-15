import { findOptionalFormSchemaFieldsRejectingEmptyValue } from "@neckar-hub/typescript-utils/zod-utils";
import { describe, expect, it } from "vitest";
import { loadTaskCases } from "./taskCasesTestSupport";
import { newCheckStaticsTemplate } from "./taskFixtures";
import { taskUpsertRequestSchema, toTaskUpsertDefaults } from "./taskUpsertRequestSchema";

interface Corpus {
  cases: { input: string; title: string | null }[];
}

const corpus = loadTaskCases<Corpus>("TaskTitle.cases.json");

describe("taskUpsertRequestSchema", () => {
  it.each(corpus.cases.map((testCase) => [`${JSON.stringify(testCase.input.slice(0, 12))} (${testCase.input.length})`, testCase] as const))(
    "decides the title %s",
    (_name, testCase) => {
      expect(taskUpsertRequestSchema.shape.title.safeParse(testCase.input).success).toBe(testCase.title !== null);
    },
  );

  it("reports a title over 200 characters as too_big with maximum 200", () => {
    expect(taskUpsertRequestSchema.shape.title.safeParse(` ${"a".repeat(201)} `).error?.issues).toMatchObject([
      { code: "too_big", origin: "string", maximum: 200 },
    ]);
  });

  it("has no optional field that rejects one of the two empty encodings", () => {
    expect(findOptionalFormSchemaFieldsRejectingEmptyValue(taskUpsertRequestSchema)).toEqual([]);
  });

  it("rejects the untouched form of a new task for its empty title as a missing required value", () => {
    expect(taskUpsertRequestSchema.safeParse(toTaskUpsertDefaults(newCheckStaticsTemplate)).error?.issues).toMatchObject([
      { code: "too_small", origin: "string", minimum: 1, path: ["title"] },
    ]);
  });
});
