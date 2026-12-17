import { sharedVitestTestOptions } from "@neckar-hub/vite-config";
import { defineConfig } from "vitest/config";

export default defineConfig({
  test: {
    ...sharedVitestTestOptions,
    setupFiles: ["@neckar-hub/vite-config/vitest-jsdom-setup"],
    environment: "jsdom",
    include: ["./src/**/*.{test,spec}.{ts,tsx}"],
  },
});
