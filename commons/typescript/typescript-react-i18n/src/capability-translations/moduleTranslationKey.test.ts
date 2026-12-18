import { describe, expect, it } from "vitest";
import { moduleTranslationKey } from "./moduleTranslationKey";

describe("moduleTranslationKey", () => {
  it("turns the namespace separator into a key segment", () => {
    expect(moduleTranslationKey("patterns:book-orders")).toBe("modules.patterns.book-orders");
  });
});
