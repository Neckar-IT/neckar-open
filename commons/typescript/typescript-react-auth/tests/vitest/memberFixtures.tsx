import { I18nProvider } from "@neckar-hub/typescript-react-i18n";
import { createQueryClient, QueryClientProvider } from "@neckar-hub/typescript-react-query";
import type { MemberListResponse, MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import type { ReactElement, ReactNode } from "react";
import { vi } from "vitest";
import type { MemberApi } from "../../src/members/memberApi";

export const mara: MemberView = {
  userId: "5b0c8d2e-0000-4000-8000-000000000002",
  email: "mara@example.org",
  firstName: "Mara",
  lastName: "Member",
  displayName: "Mara Member",
  roleLabel: "member",
  capabilities: ["core:read-data", "core:write-data"],
  isOwner: false,
  joinedAt: "2026-11-18T09:00:00Z",
};

export const olga: MemberView = {
  ...mara,
  userId: "5b0c8d2e-0000-4000-8000-000000000001",
  email: "olga@example.org",
  firstName: "Olga",
  lastName: "Owner",
  displayName: "Olga Owner",
  roleLabel: "owner",
  isOwner: true,
};

function memberPage(members: MemberView[]): MemberListResponse {
  return {
    type: "good",
    data: members,
    paginationInfo: { pageIndex: 0, pageSize: 20, pageCount: 1, filteredElementsCount: members.length, totalElementsCount: members.length },
    filterState: {},
  };
}

/** Every route answers the good variant with `members`; each test overrides what it checks. */
export function fakeMemberApi(members: MemberView[] = [olga, mara]) {
  return {
    listMembers: vi.fn<MemberApi["listMembers"]>().mockResolvedValue(memberPage(members)),
    listGrantableRoles: vi.fn<MemberApi["listGrantableRoles"]>().mockResolvedValue({ type: "good", data: ["Admin", "Member", "Viewer"] }),
    changeMemberRole: vi.fn<MemberApi["changeMemberRole"]>(),
    removeMember: vi.fn<MemberApi["removeMember"]>(),
    transferOwnership: vi.fn<MemberApi["transferOwnership"]>(),
  } satisfies MemberApi;
}

/** The texts a product keeps for its roles, in the product namespace `translation`. */
const productRoleTexts = {
  en: { translation: { RoleLabel: { member: "Team member" }, enums: { InvitationRole: { Admin: "Administrator" } } } },
};

/** English texts, the role texts of a product and a fresh query client. */
export function MemberTestProviders({ children }: { children: ReactNode }): ReactElement {
  return (
    <I18nProvider languageResources={productRoleTexts}>
      <QueryClientProvider client={createQueryClient()}>{children}</QueryClientProvider>
    </I18nProvider>
  );
}
