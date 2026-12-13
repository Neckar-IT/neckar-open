import { FeatureFlag, FeatureFlags, FeatureFlagsSupport } from "@neckar-hub/typescript-utils/feature-flags";
import axios, { type AxiosHeaders, type InternalAxiosRequestConfig } from "axios";
import { afterEach, describe, expect, it } from "vitest";
import { registerFeatureFlagsAxiosInterceptor } from "./registerFeatureFlagsAxiosInterceptor";

async function sentHeaders(): Promise<AxiosHeaders> {
  const instance = axios.create();
  registerFeatureFlagsAxiosInterceptor(instance);

  let captured: AxiosHeaders | undefined;
  await instance.get("/probe", {
    adapter: async (config: InternalAxiosRequestConfig) => {
      captured = config.headers;
      return { data: null, status: 200, statusText: "OK", headers: {}, config };
    },
  });
  if (captured === undefined) {
    throw new Error("The adapter received no request");
  }
  return captured;
}

describe("registerFeatureFlagsAxiosInterceptor", () => {
  afterEach(() => {
    FeatureFlagsSupport.flags = FeatureFlags.empty;
  });

  it("sends no feature flags header when no flag is active", async () => {
    FeatureFlagsSupport.flags = FeatureFlags.empty;

    const headers = await sentHeaders();

    expect(headers.has(FeatureFlags.HeaderKey)).toBe(false);
  });

  it("sends the active flag as the feature flags header", async () => {
    FeatureFlagsSupport.flags = new FeatureFlags([FeatureFlag.forKey("slowUI")]);

    const headers = await sentHeaders();

    expect(headers.get(FeatureFlags.HeaderKey)).toBe("slowUI");
  });
});
