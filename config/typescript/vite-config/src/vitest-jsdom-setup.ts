import { cleanup } from "@testing-library/react";
import { afterAll, afterEach, vi } from "vitest";

/**
 * ```ts
 * setupFiles: ["@neckar-hub/vite-config/vitest-jsdom-setup", "./tests/vitest/.vitest/vitest-setup.ts"],
 * ```
 */

afterEach(() => {
  cleanup();
});

// `isolate: false` in `sharedVitestTestOptions` lets the test files of a package share one worker, which keeps
// the modules a file mocked in the module cache for the next file.
afterAll(() => {
  vi.resetModules();
});

/**
 * jsdom lacks `scrollIntoView`, which the shadcn select and cmdk call.
 */
window.HTMLElement.prototype.scrollIntoView = vi.fn();

/**
 * jsdom lacks `ResizeObserver`, which Radix-based fields (date picker, popovers) and `ResponsiveTable` observe on mount.
 */
class MockResizeObserver {
  observe(): void {}
  unobserve(): void {}
  disconnect(): void {}
}

// eslint-disable-next-line @typescript-eslint/no-explicit-any
window.ResizeObserver = MockResizeObserver as any;
