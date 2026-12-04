/**
 * Imports
 */

import { describe, expect, it } from "vitest";
import { variantOf } from "./variantOf";

/**
 * Tests
 */

type Shape = { type: "Circle"; radius: number } | { type: "Square"; side: number };

describe("variantOf", () => {
  it("returns the value narrowed to the named variant", () => {
    const shape = { type: "Circle", radius: 2.5 } as Shape;

    const circle = variantOf(shape, "Circle") satisfies { type: "Circle"; radius: number };

    expect(circle).toBe(shape);
  });

  it("throws naming both variants when the value is another variant", () => {
    const square = { type: "Square", side: 4 } as Shape;

    expect(() => variantOf(square, "Circle")).toThrow("Expected a Circle, the value is a Square");
  });
});
