import { toast } from "@neckar-hub/typescript-react-ui/feedback";
import { ConfirmationDialog } from "@neckar-hub/typescript-react-ui/overlays";
import { TitleWithEntity } from "@neckar-hub/typescript-react-ui/text";
import type { MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactElement } from "react";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import type { MemberApi } from "./memberApi";
import { MemberDisplayName } from "./MemberDisplayName";
import { useOwnershipTransferMutation } from "./memberMutations";

interface TransferOwnershipDialogProps {
  api: MemberApi;
  member: MemberView;
  onOpenChange: (open: boolean) => void;
}

/**
 * Confirms handing the Owner role to the member; the caller becomes Admin.
 */
export function TransferOwnershipDialog({ api, member, onOpenChange }: TransferOwnershipDialogProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const { mutateAsync: transferOwnership } = useOwnershipTransferMutation(api);

  const handleTransfer = async () => {
    const response = await transferOwnership({ newOwnerUserId: member.userId });
    switch (response.type) {
      case "good":
        toast.success(t("members.transferOwnership.messages.transferred"));
        break;
      case "bad/NotFound":
        toast.error(t("members.transferOwnership.messages.notFound"));
        break;
      case "bad/AlreadyOwner":
        toast.error(t("members.transferOwnership.messages.alreadyOwner"));
        break;
      default:
        throw new Error(`Unhandled TransferOwnershipResponse: ${(response satisfies never as { type: string }).type}`);
    }
    onOpenChange(false);
  };

  return (
    <ConfirmationDialog
      title={
        <TitleWithEntity label={t("members.transferOwnership.title")}>
          <MemberDisplayName member={member} />
        </TitleWithEntity>
      }
      description={t("members.transferOwnership.description")}
      textKeys={{ confirm: t("members.transferOwnership.confirm") }}
      onConfirm={handleTransfer}
      onOpenChange={onOpenChange}
    />
  );
}
