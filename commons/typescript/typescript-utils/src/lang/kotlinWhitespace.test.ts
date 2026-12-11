import { describe, expect, it } from "vitest";
import { isKotlinBlank, isKotlinWhitespace } from "./kotlinWhitespace";

describe("isKotlinWhitespace", () => {
  it.each([" ", "\u00A0", "\u2007", "\u202F", "\u2028", "\t", "\u001C", "\u001F"])("counts %j", (unit) => {
    expect(isKotlinWhitespace(unit)).toBe(true);
  });

  it.each(["a", "\uFEFF", "\u0085", "\u001B"])("leaves out %j", (unit) => {
    expect(isKotlinWhitespace(unit)).toBe(false);
  });

  it("refuses more than one unit", () => {
    expect(() => isKotlinWhitespace("a b")).toThrow();
  });
});

describe("isKotlinBlank", () => {
  it("holds for the empty string and for whitespace only", () => {
    expect([isKotlinBlank(""), isKotlinBlank(" \u00A0\u001F")]).toEqual([true, true]);
  });

  it("fails for a text with one other unit", () => {
    expect(isKotlinBlank(" \uFEFF ")).toBe(false);
  });
});
