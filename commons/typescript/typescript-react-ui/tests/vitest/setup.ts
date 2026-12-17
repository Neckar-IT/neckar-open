import "@testing-library/jest-dom/vitest";
import { afterEach, vi } from "vitest";

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  resetPointerEventsCheck();
});

/**
 * user-event caches the `pointer-events` check on the element, and `document.body` outlives the test file in a worker
 * that does not isolate files; the cached `none` of a modal dialog then rejects the click of a later test.
 */
function resetPointerEventsCheck(): void {
  for (const symbol of Object.getOwnPropertySymbols(document.body)) {
    if (symbol.description === "Last check for pointer-events") {
      Reflect.deleteProperty(document.body, symbol);
    }
  }
}

/**
 * JSDOM does not implement matchMedia: ThemeProvider reads and subscribes to it, SidebarProvider only subscribes and reads
 * `window.innerWidth`. Every query answers `false`, light mode for ThemeProvider. The cast covers the deprecated
 * `addListener` and `removeListener`, which neither provider calls.
 */
window.matchMedia = (query: string): MediaQueryList =>
  Object.assign(new EventTarget(), { matches: false, media: query, onchange: null }) as MediaQueryList;
