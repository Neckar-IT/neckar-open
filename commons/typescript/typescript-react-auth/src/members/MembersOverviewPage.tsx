import { Page, PageSection, PageSectionHeader, PageSectionHeading } from "@neckar-hub/typescript-react-ui/layout";
import { createEntityDialogAtom, useOpenEntityDialog } from "@neckar-hub/typescript-react-ui/overlays";
import { QueriesData } from "@neckar-hub/typescript-react-ui/query-handling";
import type { MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactElement, ReactNode } from "react";
import { CoreCapability, useHasCapability } from "../context/capabilities";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import type { MemberApi } from "./memberApi";
import { useMemberDataSliceControllerFromUrl } from "./MemberDataSliceController";
import { useGrantableRolesQuery, useMembersQuery } from "./memberQueries";
import { MembersTable } from "./MembersTable";
import { TransferOwnershipDialog } from "./TransferOwnershipDialog";

// `<DialogRegistry />` renders the dialog outside the page, so the entity carries the routes of the product.
const memberToBecomeOwner = createEntityDialogAtom<{ api: MemberApi; member: MemberView }>(({ entity, onOpenChange }) => (
  <TransferOwnershipDialog api={entity.api} member={entity.member} onOpenChange={onOpenChange} />
));

export interface MembersOverviewPageProps {
  api: MemberApi;
  /** The role labels of the product, the options of the role filter. */
  roleLabels: string[];
  /** Rendered beside the heading of the members, e.g. the invite button of the product. */
  actions?: ReactNode;
  /** Rendered below the members, e.g. the pending invitations of the product. */
  invitations?: ReactNode;
}

/**
 * The member management of the caller's tenant for a user holding `core:manage-members`; every other user reads that the
 * permission is missing. The backend enforces the same capability on every route under `api/tenant/members`.
 */
export function MembersOverviewPage(props: MembersOverviewPageProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const canManageMembers = useHasCapability(CoreCapability.ManageMembers);

  if (!canManageMembers) {
    return (
      <Page>
        <PageSection>
          <PageSectionHeading level="primary">{t("members.title")}</PageSectionHeading>
          <p className="text-muted-foreground">{t("members.accessDenied")}</p>
        </PageSection>
      </Page>
    );
  }

  return <MembersOverviewContent {...props} />;
}

function MembersOverviewContent({ api, roleLabels, actions, invitations }: MembersOverviewPageProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const dataSliceController = useMemberDataSliceControllerFromUrl();
  const membersQuery = useMembersQuery(api, dataSliceController.params);
  const grantableRolesQuery = useGrantableRolesQuery(api);
  // The RoleCatalog of the product grants `core:manage-tenant` to the Owner role alone.
  const canTransferOwnership = useHasCapability(CoreCapability.ManageTenant);
  const openTransferOwnershipDialog = useOpenEntityDialog(memberToBecomeOwner);

  return (
    <Page>
      <PageSection>
        <PageSectionHeader>
          <PageSectionHeading level="primary">{t("members.title")}</PageSectionHeading>
          {actions}
        </PageSectionHeader>

        <QueriesData queries={[grantableRolesQuery]}>
          {([grantableRoles]) => (
            <MembersTable
              api={api}
              membersQuery={membersQuery}
              dataSliceController={dataSliceController}
              roleLabels={roleLabels}
              grantableRoles={grantableRoles}
              onTransferOwnership={canTransferOwnership ? (member) => openTransferOwnershipDialog({ api, member }) : undefined}
            />
          )}
        </QueriesData>
      </PageSection>

      {invitations}
    </Page>
  );
}
