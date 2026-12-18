import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";
import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { MissingPermissionError } from "@neckar-hub/typescript-react-query";
import { CoreCapability, useCan, useRequireCan, useTenantId } from "./capabilities";
import { userWithCapabilities } from "../testSupport";
import { UserContextProvider } from "./UserContext";

function userOf(tenant: UserDetails["tenant"]): UserDetails {
  return {
    id: "00000000-0000-0000-0000-000000000001",
    email: "test-user@email.com",
    firstName: "Test",
    lastName: "User",
    loginName: "test-user",
    environment: [],
    avatarUrl: null,
    tenant,
    capabilities: [],
    modules: [],
    roleLabel: null,
    fixedUser: false,
  };
}

function tenantIdOf(user: UserDetails): string | null {
  return renderHook(() => useTenantId(), {
    wrapper: ({ children }) => <UserContextProvider user={user}>{children}</UserContextProvider>,
  }).result.current;
}

describe("useTenantId", () => {
  it("answers the id of the tenant the user acts for", () => {
    expect(tenantIdOf(userOf({ id: "b2c3d4e5-f6a7-8901-bcde-f12345678901", name: "Buchclub Tübingen" }))).toBe(
      "b2c3d4e5-f6a7-8901-bcde-f12345678901",
    );
  });

  it("answers null for a user without tenant", () => {
    expect(tenantIdOf(userOf(null))).toBeNull();
  });
});

const BookOrders = "patterns:book-orders";

describe("useCan", () => {
  it("answers true with the capability and a license for the module", () => {
    const wrapper = userWithCapabilities([CoreCapability.WriteData], { modules: [BookOrders] });
    expect(renderHook(() => useCan(CoreCapability.WriteData, BookOrders), { wrapper }).result.current).toBe(true);
  });

  it("answers false without a license for the module", () => {
    const wrapper = userWithCapabilities([CoreCapability.WriteData]);
    expect(renderHook(() => useCan(CoreCapability.WriteData, BookOrders), { wrapper }).result.current).toBe(false);
  });

  it("answers false without the capability", () => {
    const wrapper = userWithCapabilities([CoreCapability.ReadData], { modules: [BookOrders] });
    expect(renderHook(() => useCan(CoreCapability.WriteData, BookOrders), { wrapper }).result.current).toBe(false);
  });

  it("checks only the capability without a module", () => {
    const wrapper = userWithCapabilities([CoreCapability.WriteData]);
    expect(renderHook(() => useCan(CoreCapability.WriteData), { wrapper }).result.current).toBe(true);
  });
});

describe("useRequireCan", () => {
  function thrownBy(capabilities: string[], modules: string[]): unknown {
    try {
      renderHook(() => useRequireCan(CoreCapability.WriteData, BookOrders), { wrapper: userWithCapabilities(capabilities, { modules }) });
    } catch (error) {
      return error;
    }
    return undefined;
  }

  it("passes with the capability and a license for the module", () => {
    expect(thrownBy([CoreCapability.WriteData], [BookOrders])).toBeUndefined();
  });

  it("throws naming the module in the first render", () => {
    const error = thrownBy([CoreCapability.WriteData], []);
    expect(error).toBeInstanceOf(MissingPermissionError);
    expect((error as MissingPermissionError).missing).toEqual({ missingModule: BookOrders });
  });

  it("names the capability first when both are missing", () => {
    const error = thrownBy([], []);
    expect(error).toBeInstanceOf(MissingPermissionError);
    expect((error as MissingPermissionError).missing).toEqual({ missingCapability: CoreCapability.WriteData });
  });
});
