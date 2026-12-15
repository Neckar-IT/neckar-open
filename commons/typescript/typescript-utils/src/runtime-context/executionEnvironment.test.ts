/**
 * Imports
 */

import { describe, expect, it } from "vitest";
import { ExecutionEnvironment } from "../openapi-types";
import { narrowExecutionEnvironment } from "./executionEnvironment";

/**
 * Tests
 */

describe("narrowExecutionEnvironment", () => {
  it("accepts every environment the generated enum knows", () => {
    for (const environment of Object.values(ExecutionEnvironment)) {
      expect(narrowExecutionEnvironment(environment)).toBe(environment);
    }
  });

  it("reports an environment it does not know as absent, rather than guessing a constant", () => {
    expect(narrowExecutionEnvironment("Nomad")).toBeUndefined();
  });
});
