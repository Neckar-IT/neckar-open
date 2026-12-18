import { renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it } from "vitest";
import { CoreCapability } from "../context/capabilities";
import { userWithCapabilities } from "../testSupport";
import { useMayImpersonate } from "./useMayImpersonate";

describe("useMayImpersonate", () => {
  beforeEach(() => {
    window.sessionStorage.clear();
  });

  it("allows a user with the capability to impersonate", () => {
    const { result } = renderHook(() => useMayImpersonate(), { wrapper: userWithCapabilities([CoreCapability.ImpersonateUsers]) });

    expect(result.current).toBe(true);
  });

  it("refuses the fixed user of a demo stage, whatever capability it holds", () => {
    const { result } = renderHook(() => useMayImpersonate(), {
      wrapper: userWithCapabilities([CoreCapability.ImpersonateUsers], { fixedUser: true }),
    });

    expect(result.current).toBe(false);
  });
});
