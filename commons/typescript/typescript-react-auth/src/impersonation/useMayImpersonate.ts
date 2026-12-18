import { CoreCapability, useHasCapability } from "../context/capabilities";
import { useUser } from "../context/UserContext";
import { readImpersonatedUserId } from "./impersonationStorage";

/**
 * Whether the signed-in user may start an impersonation in this tab. False while the tab already impersonates: a second pick would
 * silently replace the user this tab acts as. False for a fixed user, whose demo stage has no other user to act as.
 */
export function useMayImpersonate(): boolean {
  const user = useUser();
  return useHasCapability(CoreCapability.ImpersonateUsers) && readImpersonatedUserId() === null && !user.fixedUser;
}
