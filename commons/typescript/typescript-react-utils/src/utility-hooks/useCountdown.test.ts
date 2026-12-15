import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vitest } from "vitest";
import { testModeWindowProperty } from "../test-mode/isTestMode";
import { useCountdown } from "./useCountdown";

beforeEach(() => {
  vitest.useFakeTimers();
});

afterEach(() => {
  vitest.useRealTimers();
  window[testModeWindowProperty] = undefined;
});

// Counting, stopping and resetting come from usehooks-ts; only initiallyRunning is our own.
describe("useCountdown()", () => {
  it("does not tick before startCountdown without initiallyRunning", () => {
    const { result } = renderHook(() => useCountdown({ countStart: 60, intervalMs: 1000 }));

    act(() => {
      vitest.advanceTimersByTime(3000);
    });

    expect(result.current[0]).toBe(60);
  });

  it("starts on mount with initiallyRunning", () => {
    const { result } = renderHook(() => useCountdown({ countStart: 60, intervalMs: 1000, initiallyRunning: true }));

    act(() => {
      vitest.advanceTimersByTime(1000);
    });

    expect(result.current[0]).toBe(59);
  });

  it("does not tick with initiallyRunning in test mode", () => {
    window[testModeWindowProperty] = true;
    const { result } = renderHook(() => useCountdown({ countStart: 60, intervalMs: 1000, initiallyRunning: true }));

    act(() => {
      vitest.advanceTimersByTime(3000);
    });

    expect(result.current[0]).toBe(60);
  });
});
