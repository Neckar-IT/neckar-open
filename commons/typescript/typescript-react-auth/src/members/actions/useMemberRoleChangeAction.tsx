import { enumTranslationKeys, useTranslation } from "@neckar-hub/typescript-react-i18n";
import type { Action } from "@neckar-hub/typescript-react-ui/actions";
import { toast, withActionFailedToast } from "@neckar-hub/typescript-react-ui/feedback";
import { type ChangeMemberRoleResponse, InvitationRole, type MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import { UserCogIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import type { MemberApi } from "../memberApi";
import { useMemberRoleChangeMutation } from "../memberMutations";

/**
 * One action per role that hands the member this role; a role outside `grantableRoles` is disabled.
 */
export function useMemberRoleChangeAction(api: MemberApi, member: MemberView, grantableRoles: InvitationRole[]): Action[] {
  const { t } = useEmbeddedTranslation();
  // The product translates its roles in its own namespace.
  const { t: tProduct } = useTranslation();
  const { mutateAsync: changeMemberRole, isPending } = useMemberRoleChangeMutation(api);

  const handleResponse = (response: ChangeMemberRoleResponse): void => {
    switch (response.type) {
      case "good":
        toast.success(t("members.roleChange.messages.changed"));
        break;
      case "bad/NotFound":
        toast.error(t("members.roleChange.messages.notFound"));
        break;
      case "bad/CannotModifySelf":
        toast.error(t("members.roleChange.messages.cannotModifySelf"));
        break;
      case "bad/CannotModifyOwner":
        toast.error(t("members.roleChange.messages.cannotModifyOwner"));
        break;
      case "bad/Forbidden":
        toast.error(t("members.roleChange.messages.forbidden"));
        break;
      default:
        throw new Error(`Unhandled ChangeMemberRoleResponse: ${(response satisfies never as { type: string }).type}`);
    }
  };

  return Object.values(InvitationRole).map((role) => {
    const roleText = tProduct(enumTranslationKeys(role, "InvitationRole"), { defaultValue: role });
    const label = t({ key: "members.roleChange.label", options: { role: roleText } });
    return {
      icon: <UserCogIcon />,
      label,
      disabled: !grantableRoles.includes(role),
      loading: isPending,
      onTrigger: () => {
        void (async () => {
          handleResponse(await withActionFailedToast(label, changeMemberRole({ userId: member.userId, request: { role } })));
        })();
      },
    };
  });
}
