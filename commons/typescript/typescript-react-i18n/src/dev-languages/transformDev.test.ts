import { describe, expect, it } from "vitest";
import { transformDev } from "./transformDev";

describe("transformDev", () => {
  it("should wrap a simple key in brackets", () => {
    expect(transformDev("save")).toBe("[save]");
  });
});
