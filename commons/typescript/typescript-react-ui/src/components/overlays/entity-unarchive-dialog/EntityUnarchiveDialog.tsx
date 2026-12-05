import { type ParseKeys, useTranslation } from "@neckar-hub/typescript-react-i18n";
import type { ReactElement, ReactNode } from "react";
import { toast } from "../../feedback";
import { TitleWithEntity } from "../../text/title-with-entity";
import { ConfirmationDialog } from "../confirmation-dialog";

export type UnarchiveOutcome = { readonly type: "good" } | { readonly type: `bad/${string}` };

/**
 * Translation keys of the toast after each unarchive answer.
 */
export interface EntityUnarchiveMessages {
  /**
   * Success toast of a `good` answer.
   */
  unarchived: ParseKeys;
  /**
   * Error toast of every `bad/*` answer, `bad/AlreadyActive` and `bad/NotFound` included.
   */
  failed: ParseKeys;
}

export interface EntityUnarchiveDialogProps {
  /**
   * Translation key of the label in front of `display` in the heading.
   */
  title: ParseKeys;
  /**
   * The entity to unarchive, rendered in the heading.
   */
  display: ReactNode;
  description: ParseKeys;
  /**
   * Translation key of the confirm button; also names the action in the action-failed toast.
   */
  confirmLabel: ParseKeys;
  messages: EntityUnarchiveMessages;
  unarchive: () => Promise<UnarchiveOutcome>;
  onOpenChange: (open: boolean) => void;
  /**
   * Called after a `good` answer; a rejected `unarchive` keeps the dialog open and shows the action-failed toast instead.
   */
  onUnarchived?: () => void;
}

/**
 * Dialog to confirm reactivating (unarchiving) an entity. Always open; the caller mounts it to show it and unmounts it on
 * `onOpenChange(false)`. Every answer closes the dialog and shows the toast `messages` names for it.
 */
export function EntityUnarchiveDialog({
  title,
  display,
  description,
  confirmLabel,
  messages,
  unarchive,
  onOpenChange,
  onUnarchived,
}: EntityUnarchiveDialogProps): ReactElement {
  const { t } = useTranslation();

  const handleUnarchive = async () => {
    const outcome = await unarchive();
    onOpenChange(false);

    if (outcome.type === "good") {
      toast.success(t(messages.unarchived));
      onUnarchived?.();
      return;
    }
    toast.error(t(messages.failed));
  };

  return (
    <ConfirmationDialog
      description={t(description)}
      textKeys={{ confirm: t(confirmLabel) }}
      title={<TitleWithEntity label={t(title)}>{display}</TitleWithEntity>}
      onConfirm={handleUnarchive}
      onOpenChange={onOpenChange}
    />
  );
}
