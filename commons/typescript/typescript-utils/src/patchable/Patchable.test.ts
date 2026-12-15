/**
 * Tests for Patchable type, factory functions, and type guards.
 */

import { describe, expect, it } from "vitest";
import { getPatchableValue, isPatchableDelete, isPatchableKeep, isPatchableUpdate, Patchable, patchable } from "./Patchable";

describe("Patchable", () => {
  describe("factory functions", () => {
    it("should create Update with Patchable.update()", () => {
      const update = Patchable.update("new value");

      expect(update).toEqual({ type: "Update", value: "new value" });
    });

    it("should create Keep with Patchable.keep()", () => {
      const keep = Patchable.keep();

      expect(keep).toEqual({ type: "Keep" });
    });

    it("should create Delete with Patchable.delete()", () => {
      const del = Patchable.delete();

      expect(del).toEqual({ type: "Delete" });
    });
  });

  describe("Patchable.from()", () => {
    it("should create Update from non-null value", () => {
      const patch = Patchable.from("value");

      expect(patch).toEqual({ type: "Update", value: "value" });
    });

    it("should create Delete from null", () => {
      const patch = Patchable.from(null);

      expect(patch).toEqual({ type: "Delete" });
    });

    it("should create Keep from undefined", () => {
      const patch = Patchable.from(undefined);

      expect(patch).toEqual({ type: "Keep" });
    });
  });

  describe("patchable() shorthand", () => {
    it("should map each input like Patchable.from()", () => {
      expect(patchable("value")).toEqual({ type: "Update", value: "value" });
      expect(patchable(null)).toEqual({ type: "Delete" });
      expect(patchable(undefined)).toEqual({ type: "Keep" });
    });
  });

  describe("type guards", () => {
    it("should identify Update variant", () => {
      const update: Patchable<string> = { type: "Update", value: "new value" };

      expect(isPatchableUpdate(update)).toBe(true);
      expect(isPatchableKeep(update)).toBe(false);
      expect(isPatchableDelete(update)).toBe(false);
    });

    it("should identify Keep variant", () => {
      const keep: Patchable<string> = { type: "Keep" };

      expect(isPatchableUpdate(keep)).toBe(false);
      expect(isPatchableKeep(keep)).toBe(true);
      expect(isPatchableDelete(keep)).toBe(false);
    });

    it("should identify Delete variant", () => {
      const del: Patchable<string> = { type: "Delete" };

      expect(isPatchableUpdate(del)).toBe(false);
      expect(isPatchableKeep(del)).toBe(false);
      expect(isPatchableDelete(del)).toBe(true);
    });
  });

  describe("getPatchableValue", () => {
    it("should return new value for Update", () => {
      const update: Patchable<string> = { type: "Update", value: "new value" };

      expect(getPatchableValue(update, "current")).toBe("new value");
    });

    it("should return current value for Keep", () => {
      const keep: Patchable<string> = { type: "Keep" };

      expect(getPatchableValue(keep, "current")).toBe("current");
    });

    it("should return null for Delete", () => {
      const del: Patchable<string> = { type: "Delete" };

      expect(getPatchableValue(del, "current")).toBe(null);
    });
  });
});
