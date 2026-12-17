// @vitest-environment jsdom
import { render } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import "./vitest-jsdom-setup.js";

describe("vitest-jsdom-setup", () => {
  it("stubs ResizeObserver", () => {
    expect(() => new window.ResizeObserver(() => {}).observe(document.body)).not.toThrow();
  });

  it("stubs scrollIntoView", () => {
    expect(() => document.body.scrollIntoView()).not.toThrow();
  });

  describe("after a test that renders", () => {
    it("shows the text", () => {
      render("Save");

      expect(document.body.textContent).toBe("Save");
    });

    it("has removed the rendered text", () => {
      expect(document.body.childElementCount).toBe(0);
    });
  });
});
