/**
 * Imports
 */

import { reactionToFailure } from "@neckar-hub/typescript-react-query";
import { PermissionDeniedPage } from "./missingCapabilityErrorHandler";

/**
 * Error Handler
 *
 * `PermissionDeniedPage` naming the module for an HTTP 403 with `errorCode` `AUTHZ-2` and
 * `attributes.missingModule`, and for a page whose `useRequireCan` finds the module unlicensed.
 */
export function missingModuleErrorHandler(error: unknown, errorCaughtBy: string): React.ReactNode | null {
  const reaction = reactionToFailure(error, "query");
  if (reaction.type !== "notLicensed") return null;

  return <PermissionDeniedPage error={error} errorCaughtBy={errorCaughtBy} errorCode={reaction.errorCode} missing={{ module: reaction.missingModule }} />;
}
