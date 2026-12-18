import type { Action } from "@neckar-hub/typescript-react-ui/actions";
import { createEntityDialogAtom, useOpenEntityDialog } from "@neckar-hub/typescript-react-ui/overlays";
import type { MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import { TrashIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import type { MemberApi } from "../memberApi";
import { MemberRemoveDialog } from "./remove/MemberRemoveDialog";

// `<DialogRegistry />` renders the dialog outside the page, so the entity carries the routes of the product.
const memberToRemove = createEntityDialogAtom<{ api: MemberApi; member: MemberView }>(({ entity, onOpenChange }) => (
  <MemberRemoveDialog api={entity.api} member={entity.member} onOpenChange={onOpenChange} />
));

/**
 * Opens the dialog that removes the member from the tenant.
 */
export function useMemberRemoveAction(api: MemberApi, member: MemberView): Action {
  const { t } = useEmbeddedTranslation();
  const open = useOpenEntityDialog(memberToRemove);

  return {
    icon: <TrashIcon />,
    label: t("members.remove.label"),
    variant: "destructive",
    onTrigger: () => open({ api, member }),
  };
}
