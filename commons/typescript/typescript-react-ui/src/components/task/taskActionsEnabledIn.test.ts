import type { TaskStatus } from "@neckar-hub/typescript-utils/openapi-types";
import { describe, expect, it } from "vitest";
import { taskActionsEnabledIn } from "./taskActionsEnabledIn";
import { loadTaskCases } from "./taskCasesTestSupport";

interface Corpus {
  cases: { status: TaskStatus; start: boolean; complete: boolean; edit: boolean }[];
}

const corpus = loadTaskCases<Corpus>("TaskActions.cases.json");

describe("taskActionsEnabledIn", () => {
  it.each(corpus.cases)("offers in status $status start=$start, complete=$complete and edit=$edit", (testCase) => {
    const enabled = taskActionsEnabledIn(testCase.status);

    expect({ start: enabled.start, complete: enabled.complete, edit: enabled.edit }).toEqual({
      start: testCase.start,
      complete: testCase.complete,
      edit: testCase.edit,
    });
  });
});
