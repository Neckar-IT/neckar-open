import { type Action, ActionsDropdown } from "@neckar-hub/typescript-react-ui/actions";
import type { InvitationRole, MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import { CrownIcon } from "lucide-react";
import type { ReactElement } from "react";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import { useMemberRemoveAction } from "./actions/useMemberRemoveAction";
import { useMemberRoleChangeAction } from "./actions/useMemberRoleChangeAction";
import type { MemberApi } from "./memberApi";

interface MemberActionsProps {
  api: MemberApi;
  member: MemberView;
  /** Roles the signed-in member may grant; every other role renders disabled. */
  grantableRoles: InvitationRole[];
  /** Set for the Owner alone; offers handing the Owner role to the member. */
  onTransferOwnership?: (member: MemberView) => void;
}

export function MemberActions({ api, member, grantableRoles, onTransferOwnership }: MemberActionsProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const roleChangeActions = useMemberRoleChangeAction(api, member, grantableRoles);
  const removeAction = useMemberRemoveAction(api, member);
  const transferOwnershipActions: Action[] = onTransferOwnership
    ? [{ icon: <CrownIcon />, label: t("members.transferOwnership.label"), onTrigger: () => onTransferOwnership(member) }]
    : [];

  return (
    <ActionsDropdown triggerLabel={t("members.actions.menu")} actions={[...roleChangeActions, ...transferOwnershipActions, removeAction]} />
  );
}
