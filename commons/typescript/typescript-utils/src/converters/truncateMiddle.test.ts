/**
 * Imports
 */

import { describe, expect, it } from "vitest";
import { truncateMiddle, truncateMiddleToLength } from "./truncateMiddle";

/**
 * Tests
 */

describe("truncateMiddle", () => {
  it("returns a text that fits unchanged", () => {
    expect(truncateMiddle("agent.3", () => true)).toBe("agent.3");
  });

  it("keeps as many characters at the start as at the end", () => {
    expect(truncateMiddle("neckar-hub.agent.3", (candidate) => candidate.length <= 9)).toBe("neck…nt.3");
  });

  it("keeps one character more at the end for an odd number of kept characters", () => {
    expect(truncateMiddle("neckar-hub.agent.3", (candidate) => candidate.length <= 8)).toBe("nec…nt.3");
  });

  it("returns the ellipsis alone when nothing fits", () => {
    expect(truncateMiddle("neckar-hub.agent.3", () => false)).toBe("…");
  });

  it("puts the given ellipsis between start and end", () => {
    expect(truncateMiddle("neckar-hub.agent.3", (candidate) => candidate.length <= 10, "...")).toBe("nec...nt.3");
  });
});

describe("truncateMiddleToLength", () => {
  it("counts an emoji of several code points as one character and never splits it", () => {
    expect(truncateMiddleToLength("ab👨‍👩‍👧cdefgh🇩🇪yz", 7)).toBe("ab👨‍👩‍👧…🇩🇪yz");
  });

  it("keeps the ellipsis alone at length 1", () => {
    expect(truncateMiddleToLength("agent.3", 1)).toBe("…");
  });

  it("rejects a length below the ellipsis", () => {
    expect(() => truncateMiddleToLength("agent.3", 0)).toThrow(RangeError);
  });
});
