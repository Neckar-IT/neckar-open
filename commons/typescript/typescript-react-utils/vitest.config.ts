import { commonsSourceExports, sharedVitestTestOptions } from "@neckar-hub/vite-config";
import { defineConfig } from "vitest/config";

export default defineConfig({
  plugins: [commonsSourceExports()],
  test: {
    ...sharedVitestTestOptions,
    environment: "jsdom",
    setupFiles: ["@neckar-hub/vite-config/vitest-jsdom-setup", "tests/vitest/setup.ts"],
    include: ["./src/**/*.{test,spec}.{ts,tsx}"],
  },
});
