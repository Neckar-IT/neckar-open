import { FeatureFlags, FeatureFlagsSupport } from "@neckar-hub/typescript-utils/feature-flags";
import type { AxiosInstance } from "axios";

/** Sends the flags of [FeatureFlagsSupport] at request time as [FeatureFlags.HeaderKey]; no header while no flag is active. */
export function registerFeatureFlagsAxiosInterceptor(instance: AxiosInstance): void {
  instance.interceptors.request.use((config) => {
    const flags = FeatureFlagsSupport.flags;
    if (!flags.isEmpty()) {
      config.headers.set(FeatureFlags.HeaderKey, flags.encodeToString());
    }
    return config;
  });
}
