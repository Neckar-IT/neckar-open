import { describe, expect, it } from "vitest";
import { transformLarge } from "./transformLarge";

describe("transformLarge", () => {
  it("should wrap the repeated ÅŴÑgjp pattern in start and end markers", () => {
    expect(transformLarge("Speichern")).toBe("«ÅŴÑgjpÅŴÑgjpÅŴÑgjpÅŴÑgjpÅŴ»");
  });

  it("should match the MIN_ADDITION + ceil(len * 1.5) formula", () => {
    expect(transformLarge("OK").slice(1, -1).length).toBe(15);
    expect(transformLarge("Speichern").slice(1, -1).length).toBe(26);
    expect(transformLarge("Autor erfolgreich gespeichert.").slice(1, -1).length).toBe(57);
  });

  it("should inflate the empty string to the minimum addition length", () => {
    const content = transformLarge("").slice(1, -1);

    expect(content.length).toBe(12);
    expect(content).toMatch(/^[ÅŴÑgjp]+$/);
  });

  it("should treat the input as a single segment regardless of placeholders", () => {
    const content = transformLarge("Hallo {{name}}").slice(1, -1);

    expect(content).toMatch(/^[ÅŴÑgjp]+$/);
    expect(content).not.toContain("{{");
  });
});
