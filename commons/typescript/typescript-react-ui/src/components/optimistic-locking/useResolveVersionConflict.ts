import { resetQueriesExceptPrevented, useQueryClient } from "@neckar-hub/typescript-react-query";
import { useAskVersionConflictDecision, type VersionConflictQuestion } from "./useAskVersionConflictDecision";
import type { VersionConflictDecision } from "./VersionConflictDialog";

/** The answer of a write whose base version is no longer the stored one. */
export interface VersionConflictResponse {
  type: "bad/VersionConflict";
  baseVersion: number | null;
  actualVersion: number;
}

interface VersionConflictHandling extends Pick<VersionConflictQuestion, "messages"> {
  /** Writes the input again on the stored version; without it the dialog offers no `SaveAnyway`. */
  writeAgain?: (actualVersion: number) => Promise<void>;
}

/**
 * Asks the user through the version conflict dialog and runs the decision at once: `Reload` loads the stored state,
 * `SaveAnyway` calls `writeAgain` with the stored version, `Cancel` leaves the input as it is. Answers the decision.
 */
export function useResolveVersionConflict(): (
  response: VersionConflictResponse,
  handling: VersionConflictHandling,
) => Promise<VersionConflictDecision> {
  const askVersionConflictDecision = useAskVersionConflictDecision();
  const queryClient = useQueryClient();

  return async (response, { messages, writeAgain }) => {
    const decision = await askVersionConflictDecision({
      messages,
      resolutions: writeAgain === undefined ? ["Reload"] : undefined,
    });
    switch (decision) {
      case "Cancel":
        return decision;
      case "Reload":
        void resetQueriesExceptPrevented(queryClient);
        return decision;
      case "SaveAnyway":
        if (writeAgain === undefined) throw new Error("SaveAnyway was decided although the dialog did not offer it");
        await writeAgain(response.actualVersion);
        return decision;
      default:
        throw new Error(`Unexpected value in Switch Statement: decision`);
    }
  };
}
