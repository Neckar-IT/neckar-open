import { describe, expect, it } from "vitest";
import { taskCreateRequestSchema } from "./taskCreateRequestSchema";
import { checkStaticsTask } from "./taskFixtures";
import { toTaskCreateRequest } from "./toTaskCreateRequest";

describe("toTaskCreateRequest", () => {
  it("sends empty optional fields as null and the references of the page", () => {
    const values = taskCreateRequestSchema.parse({
      title: "Statik prüfen",
      description: undefined,
      dueDate: "2026-10-27",
      assignee: undefined,
    });

    expect(toTaskCreateRequest(values, checkStaticsTask.references)).toEqual({
      title: "Statik prüfen",
      description: null,
      dueDate: "2026-10-27",
      assignee: null,
      references: checkStaticsTask.references,
    });
  });
});
