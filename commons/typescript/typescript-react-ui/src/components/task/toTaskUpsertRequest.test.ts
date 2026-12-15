import { describe, expect, it } from "vitest";
import { checkStaticsTask } from "./taskFixtures";
import { taskUpsertRequestSchema } from "./taskUpsertRequestSchema";
import { toTaskUpsertRequest } from "./toTaskUpsertRequest";

describe("toTaskUpsertRequest", () => {
  const values = taskUpsertRequestSchema.parse({
    id: checkStaticsTask.id,
    title: "Statik des Dachs prüfen",
    description: undefined,
    dueDate: undefined,
    references: checkStaticsTask.references,
  });

  it("sends empty optional fields as null with id and references of the form", () => {
    expect(toTaskUpsertRequest(values, null)).toEqual({
      id: checkStaticsTask.id,
      title: "Statik des Dachs prüfen",
      description: null,
      dueDate: null,
      references: checkStaticsTask.references,
      baseVersion: null,
    });
  });

  it("sends the loaded version of a stored task", () => {
    expect(toTaskUpsertRequest(values, 2)).toMatchObject({ baseVersion: 2 });
  });
});
