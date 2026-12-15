/**
 * Tests for PatchableRequired type, factory functions, and type guards.
 */

import { describe, expect, it } from "vitest";
import {
  getPatchableRequiredValue,
  isPatchableRequiredKeep,
  isPatchableRequiredUpdate,
  PatchableRequired,
  patchableRequired,
} from "./PatchableRequired";

describe("PatchableRequired", () => {
  describe("factory functions", () => {
    it("should create Update with PatchableRequired.update()", () => {
      const update = PatchableRequired.update("new value");

      expect(update).toEqual({ type: "Update", value: "new value" });
    });

    it("should create Keep with PatchableRequired.keep()", () => {
      const keep = PatchableRequired.keep();

      expect(keep).toEqual({ type: "Keep" });
    });

    it("should NOT have a delete() method", () => {
      expect("delete" in PatchableRequired).toBe(false);
    });
  });

  describe("PatchableRequired.from()", () => {
    it("should create Update from non-undefined value", () => {
      const patch = PatchableRequired.from("value");

      expect(patch).toEqual({ type: "Update", value: "value" });
    });

    it("should create Keep from undefined", () => {
      const patch = PatchableRequired.from(undefined);

      expect(patch).toEqual({ type: "Keep" });
    });

    it("should treat null as Update (not Delete)", () => {
      const patch = PatchableRequired.from(null);

      expect(patch).toEqual({ type: "Update", value: null });
    });
  });

  describe("patchableRequired() shorthand", () => {
    it("should map each input like PatchableRequired.from()", () => {
      expect(patchableRequired("value")).toEqual({ type: "Update", value: "value" });
      expect(patchableRequired(null)).toEqual({ type: "Update", value: null });
      expect(patchableRequired(undefined)).toEqual({ type: "Keep" });
    });
  });

  describe("type guards", () => {
    it("should identify Update variant", () => {
      const update: PatchableRequired<string> = { type: "Update", value: "new value" };

      expect(isPatchableRequiredUpdate(update)).toBe(true);
      expect(isPatchableRequiredKeep(update)).toBe(false);
    });

    it("should identify Keep variant", () => {
      const keep: PatchableRequired<string> = { type: "Keep" };

      expect(isPatchableRequiredUpdate(keep)).toBe(false);
      expect(isPatchableRequiredKeep(keep)).toBe(true);
    });
  });

  describe("getPatchableRequiredValue", () => {
    it("should return new value for Update", () => {
      const update: PatchableRequired<string> = { type: "Update", value: "new value" };

      expect(getPatchableRequiredValue(update, "current")).toBe("new value");
    });

    it("should return current value for Keep", () => {
      const keep: PatchableRequired<string> = { type: "Keep" };

      expect(getPatchableRequiredValue(keep, "current")).toBe("current");
    });
  });
});
