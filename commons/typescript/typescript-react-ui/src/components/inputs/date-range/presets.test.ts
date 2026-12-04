import { expect, it } from "vitest";
import { thisMonth } from "./presets";

it("ends thisMonth on the leap day", () => {
  expect(thisMonth.range(new Date(2028, 1, 10))).toEqual({ from: new Date(2028, 1, 1), to: new Date(2028, 1, 29) });
});
