/**
 * Thrown while rendering a page the current user may not open, by `useRequireCan` of
 * `@neckar-hub/typescript-react-auth`. [reactionToFailure] answers it like a 403 of the backend:
 * [missing] names the capability the role lacks or the module no license of the tenant contains.
 */
export class MissingPermissionError extends Error {
  readonly missing: { missingCapability: string } | { missingModule: string };

  constructor(missing: MissingPermissionError["missing"]) {
    super("missingCapability" in missing ? `Capability ${missing.missingCapability} required` : `Module ${missing.missingModule} not licensed`);
    this.name = "MissingPermissionError";
    this.missing = missing;
  }
}
