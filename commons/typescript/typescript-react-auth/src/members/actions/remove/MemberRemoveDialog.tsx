import { toast } from "@neckar-hub/typescript-react-ui/feedback";
import { DestructiveConfirmationDialog } from "@neckar-hub/typescript-react-ui/overlays";
import { TitleWithEntity } from "@neckar-hub/typescript-react-ui/text";
import type { MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactElement } from "react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import type { MemberApi } from "../../memberApi";
import { MemberDisplayName } from "../../MemberDisplayName";
import { useMemberRemoveMutation } from "../../memberMutations";

interface MemberRemoveDialogProps {
  api: MemberApi;
  member: MemberView;
  onOpenChange: (open: boolean) => void;
}

/**
 * Confirms removal of a member from the tenant; the backend answers a bad variant per rejection of the role hierarchy.
 */
export function MemberRemoveDialog({ api, member, onOpenChange }: MemberRemoveDialogProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const { mutateAsync: removeMember } = useMemberRemoveMutation(api);

  const handleRemove = async () => {
    const response = await removeMember(member.userId);
    onOpenChange(false);
    switch (response.type) {
      case "good":
        toast.success(t("members.remove.messages.removed"));
        break;
      case "bad/NotFound":
        toast.error(t("members.remove.messages.notFound"));
        break;
      case "bad/CannotRemoveSelf":
        toast.error(t("members.remove.messages.cannotRemoveSelf"));
        break;
      case "bad/CannotRemoveOwner":
        toast.error(t("members.remove.messages.cannotRemoveOwner"));
        break;
      case "bad/Forbidden":
        toast.error(t("members.remove.messages.forbidden"));
        break;
      default:
        throw new Error(`Unhandled RemoveMemberResponse: ${(response satisfies never as { type: string }).type}`);
    }
  };

  return (
    <DestructiveConfirmationDialog
      title={
        <TitleWithEntity label={t("members.remove.title")}>
          <MemberDisplayName member={member} />
        </TitleWithEntity>
      }
      description={t("members.remove.description")}
      textKeys={{ confirm: t("members.remove.confirm") }}
      onConfirm={handleRemove}
      onOpenChange={onOpenChange}
    >
      <p className="text-muted-foreground text-sm">{t("members.remove.irreversible")}</p>
    </DestructiveConfirmationDialog>
  );
}
