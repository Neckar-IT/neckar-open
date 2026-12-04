import { afterEach, describe, expect, it, vi } from "vitest";
import { localDevServerHost, localDevServerOrigin } from "./local-dev-server-host.js";

afterEach(() => {
  vi.unstubAllEnvs();
});

describe("localDevServerHost", () => {
  it.each(["fd10:11:12::13", "192.0.2.7"])("returns the value of VITE_HOST=%s", (viteHost) => {
    vi.stubEnv("VITE_HOST", viteHost);

    expect(localDevServerHost()).toBe(viteHost);
  });

  it("returns the loopback address without VITE_HOST", () => {
    vi.stubEnv("VITE_HOST", undefined);

    expect(localDevServerHost()).toBe("127.0.0.1");
  });

  it.each(["0.0.0.0", "::", "true"])("rejects VITE_HOST=%s, which listens on every interface", (viteHost) => {
    vi.stubEnv("VITE_HOST", viteHost);

    expect(() => localDevServerHost()).toThrow("listens on every interface");
  });

  it("returns the loopback address for an empty VITE_HOST", () => {
    vi.stubEnv("VITE_HOST", "");

    expect(localDevServerHost()).toBe("127.0.0.1");
  });
});

describe("localDevServerOrigin", () => {
  it.each([
    ["fd10:11:12::13", "http://[fd10:11:12::13]:11100"],
    ["192.0.2.7", "http://192.0.2.7:11100"],
  ])("writes VITE_HOST=%s as %s", (viteHost, origin) => {
    vi.stubEnv("VITE_HOST", viteHost);

    expect(localDevServerOrigin(11100)).toBe(origin);
  });
});
