/**
 * Imports
 */

import { MissingPermissionError } from "@neckar-hub/typescript-react-query";
import { useUser } from "./UserContext";

/**
 * Capabilities every product shares, mirroring `it.neckar.open.authorization.CoreCapability`.
 * A product declares its own keys next to these, in the same `<namespace>:<action>` form.
 */
export const CoreCapability = {
  ReadData: "core:read-data",
  WriteData: "core:write-data",
  DeleteData: "core:delete-data",
  ManageMembers: "core:manage-members",
  ManageTenant: "core:manage-tenant",
  OperateProduct: "core:operate-product",
  ImpersonateUsers: "core:impersonate-users",
} as const;

/**
 * The capabilities of the current user, as the `me` response delivered them. Empty in a product
 * that grants none — every gate below then simply stays closed.
 */
export function useCapabilities(): string[] {
  return useUser().capabilities ?? [];
}

/**
 * Whether the current user holds [capability]. The endpoints check the same key, so a visible
 * action and an accepted request cannot disagree.
 */
export function useHasCapability(capability: string): boolean {
  return useCapabilities().includes(capability);
}

/**
 * The modules the licenses of the current user's tenant grant, as the `me` response delivered them.
 * Empty in a product without licenses.
 */
export function useModules(): string[] {
  return useUser().modules;
}

/**
 * Whether the role grants [capability] and a license of the tenant contains [module], the pair the
 * endpoints check. Without [module] only the capability counts.
 */
export function useCan(capability: string, module?: string): boolean {
  const capabilities = useCapabilities();
  const modules = useModules();
  return missingPermissionOf(capabilities, modules, capability, module) === undefined;
}

/**
 * Declares as first line of a page what the page needs. Decides synchronously from the `me`
 * response, so a page the user may not open renders no loading indicator and sends no request:
 * the hook throws [MissingPermissionError], the capability first.
 */
export function useRequireCan(capability: string, module?: string): void {
  const capabilities = useCapabilities();
  const modules = useModules();
  const missing = missingPermissionOf(capabilities, modules, capability, module);
  if (missing !== undefined) {
    throw new MissingPermissionError(missing);
  }
}

function missingPermissionOf(
  capabilities: string[],
  modules: string[],
  capability: string,
  module: string | undefined,
): MissingPermissionError["missing"] | undefined {
  if (!capabilities.includes(capability)) {
    return { missingCapability: capability };
  }
  if (module !== undefined && !modules.includes(module)) {
    return { missingModule: module };
  }
  return undefined;
}

/**
 * The id of the tenant the current user acts for. Null in a product without tenants.
 *
 * Comes from the server rather than from the token, so no frontend decodes a JWT or compares
 * against a hardcoded tenant id.
 */
export function useTenantId(): string | null {
  return useUser().tenant?.id ?? null;
}
