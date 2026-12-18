import { roleLabelText, useTranslation } from "@neckar-hub/typescript-react-i18n";
import type { QueryResult } from "@neckar-hub/typescript-react-query";
import { dateTimeColumn, type ResponsiveColumnDefinition } from "@neckar-hub/typescript-react-ui/data-display";
import { EmptyState } from "@neckar-hub/typescript-react-ui/feedback";
import { enumFilter, Filters, searchFilter } from "@neckar-hub/typescript-react-ui/filters";
import { DataSliceTable, type DataSliceTableConfig, DataSliceToolbar } from "@neckar-hub/typescript-react-ui/layout";
import {
  type InvitationRole,
  type MemberListResponse,
  type MemberListResponseFilterCriteriaState,
  MemberListResponseSortCriteria,
  type MemberView,
} from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactElement } from "react";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import { MemberActions } from "./MemberActions";
import type { MemberApi } from "./memberApi";
import type { MemberDataSliceController } from "./MemberDataSliceController";
import { MemberDisplayName } from "./MemberDisplayName";

interface MembersTableProps {
  api: MemberApi;
  membersQuery: QueryResult<MemberListResponse>;
  dataSliceController: MemberDataSliceController;
  /** The role labels of the product, the options of the role filter. */
  roleLabels: string[];
  /** Roles the signed-in member may grant. */
  grantableRoles: InvitationRole[];
  /** Set for the Owner alone; offers handing the Owner role to a member. */
  onTransferOwnership?: (member: MemberView) => void;
}

type MemberColumn = ResponsiveColumnDefinition<MemberView, MemberListResponseSortCriteria>;

/**
 * One page of the tenant's members, sortable by name, mail address, role and join time, filterable by free text and role.
 * Every member except the Owner has a row-actions menu.
 */
export function MembersTable({
  api,
  membersQuery,
  dataSliceController,
  roleLabels,
  grantableRoles,
  onTransferOwnership,
}: MembersTableProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  // The product translates its role labels in its own namespace.
  const { t: tProduct } = useTranslation();

  const columns: MemberColumn[] = [
    {
      id: "name",
      header: t("members.table.name"),
      sortBy: MemberListResponseSortCriteria.Name,
      viewOnMobile: "primary-header",
      relativeWidth: 2,
      cell: (member) => <MemberDisplayName member={member} />,
    },
    {
      id: "email",
      header: t("members.table.email"),
      sortBy: MemberListResponseSortCriteria.Email,
      cell: (member) => member.email,
    },
    {
      id: "role",
      header: t("members.table.role"),
      sortBy: MemberListResponseSortCriteria.RoleLabel,
      cell: (member) => roleLabelText(tProduct, member.roleLabel),
    },
    dateTimeColumn({
      id: "joinedAt",
      header: t("members.table.joinedAt"),
      sortBy: MemberListResponseSortCriteria.JoinedAt,
      accessor: (member) => member.joinedAt,
    }),
    {
      id: "actions",
      fixedWidth: "72px",
      viewOnMobile: "secondary-header",
      cell: (member) =>
        member.isOwner ? null : (
          <MemberActions api={api} member={member} grantableRoles={grantableRoles} onTransferOwnership={onTransferOwnership} />
        ),
    },
  ];

  const config: DataSliceTableConfig<MemberView, MemberListResponseSortCriteria, MemberListResponseFilterCriteriaState> = {
    columns,
    toolbar: () => (
      <DataSliceToolbar
        filters={
          <Filters
            // The toolbar translates in the namespace of the app; the prefix names this package's namespace.
            primary={[searchFilter(dataSliceController, { label: "auth:members.filter.search" })]}
            secondary={[
              enumFilter(dataSliceController, {
                param: "roleLabel",
                label: "auth:members.filter.role",
                values: Object.fromEntries(roleLabels.map((roleLabel) => [roleLabel, roleLabel])),
                renderOption: (roleLabel) => roleLabelText(tProduct, roleLabel),
              }),
            ]}
          />
        }
      />
    ),
    empty: <EmptyState label={t("members.empty")} />,
  };

  return <DataSliceTable query={membersQuery} dataSliceController={dataSliceController} config={config} />;
}
