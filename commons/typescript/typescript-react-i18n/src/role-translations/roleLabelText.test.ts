import type { TFunction } from "i18next";
import { beforeAll, describe, expect, it } from "vitest";
import { createGermanT } from "../german-instance/createGermanT";
import { roleLabelText } from "./roleLabelText";

let t: TFunction<"translation">;

beforeAll(async () => {
  t = await createGermanT({ de: { translation: { RoleLabel: { admin: "Administrator", owner: "Inhaber" } } } });
});

describe("roleLabelText", () => {
  it("returns the translation of a role", () => {
    expect(roleLabelText(t, "admin")).toBe("Administrator");
  });

  it("returns the roleLabel of a role without a translation", () => {
    expect(roleLabelText(t, "auditor")).toBe("auditor");
  });

  it("returns a roleLabel with nesting syntax as written", () => {
    expect(roleLabelText(t, "$t(RoleLabel.owner)")).toBe("$t(RoleLabel.owner)");
  });
});
