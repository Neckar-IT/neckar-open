import type {
  ChangeMemberRoleRequest,
  ChangeMemberRoleResponse,
  GrantableRolesResponse,
  MemberListResponse,
  MemberListResponseSortCriteria,
  RemoveMemberResponse,
  SortOrder,
  TransferOwnershipRequest,
  TransferOwnershipResponse,
} from "@neckar-hub/typescript-utils/openapi-types";

/**
 * The query parameters of `GET api/tenant/members`, so the product's generated client function fits `MemberApi.listMembers`.
 */
export interface MemberListParams {
  pageIndex?: number;
  pageSize?: number;
  sortBy?: MemberListResponseSortCriteria;
  sortOrder?: SortOrder;
  freeText?: string;
  roleLabel?: string;
}

/**
 * The member routes of the product, usually its generated client functions.
 */
export interface MemberApi {
  listMembers: (params: MemberListParams) => Promise<MemberListResponse>;
  listGrantableRoles: () => Promise<GrantableRolesResponse>;
  changeMemberRole: (userId: string, request: ChangeMemberRoleRequest) => Promise<ChangeMemberRoleResponse>;
  removeMember: (userId: string) => Promise<RemoveMemberResponse>;
  transferOwnership: (request: TransferOwnershipRequest) => Promise<TransferOwnershipResponse>;
}
