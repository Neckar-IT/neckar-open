import { afterEach, describe, expect, it, vi } from "vitest";
import { configDefaults } from "vitest/config";
import type { sharedVitestTestOptions } from "./vitest-config.js";

type SharedVitestTestOptions = typeof sharedVitestTestOptions;

// The constant is evaluated at module load, so each case needs its own evaluation under a stubbed CI.
async function optionsWithCi(ci: string | undefined): Promise<SharedVitestTestOptions> {
  vi.stubEnv("CI", ci);
  vi.resetModules();
  const { sharedVitestTestOptions } = await import("./vitest-config.js");
  return sharedVitestTestOptions;
}

async function reportersWithCi(ci: string | undefined): Promise<string[]> {
  return (await optionsWithCi(ci)).reporters;
}

describe("sharedVitestTestOptions", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("takes the dot reporter in CI", async () => {
    expect(await reportersWithCi("true")).toEqual(["dot"]);
  });

  it("leaves the reporter to Vitest outside CI", async () => {
    expect(await reportersWithCi(undefined)).toEqual(configDefaults.reporters);
  });

  it("does not alias Vitest's own defaults array", async () => {
    expect(await reportersWithCi(undefined)).not.toBe(configDefaults.reporters);
  });

  it("turns off async leak detection and isolation for every package", async () => {
    const options = await optionsWithCi(undefined);

    expect(options.detectAsyncLeaks).toBe(false);
    expect(options.isolate).toBe(false);
  });
});
