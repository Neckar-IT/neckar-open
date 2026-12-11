import { createEntityDialogAtom, useOpenEntityDialog } from "../overlays/entity-dialog";
import {
  type VersionConflictDecision,
  VersionConflictDialog,
  type VersionConflictMessages,
  type VersionConflictResolution,
} from "./VersionConflictDialog";

/** Texts and resolutions of one conflict; a value left out keeps the default of `VersionConflictDialog`. */
export interface VersionConflictQuestion {
  messages?: Partial<VersionConflictMessages>;
  resolutions?: readonly VersionConflictResolution[];
}

interface VersionConflictPrompt extends VersionConflictQuestion {
  resolve: (decision: VersionConflictDecision) => void;
}

const versionConflictPrompt = createEntityDialogAtom<VersionConflictPrompt>(({ entity, onOpenChange }) => (
  <VersionConflictDialog
    messages={entity.messages}
    resolutions={entity.resolutions}
    onDecision={(decision) => {
      entity.resolve(decision);
      onOpenChange(false);
    }}
  />
));

/**
 * Shows the {@link VersionConflictDialog} through `<DialogRegistry />` and answers the decision the user clicks;
 * closing the dialog answers `Cancel`.
 */
export function useAskVersionConflictDecision(): (question: VersionConflictQuestion) => Promise<VersionConflictDecision> {
  const open = useOpenEntityDialog(versionConflictPrompt);
  return (question) => new Promise((resolve) => open({ ...question, resolve }));
}
