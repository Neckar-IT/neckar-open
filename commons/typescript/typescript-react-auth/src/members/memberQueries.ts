import { type QueryResult, useQueryForStaticData, useQueryForTableData } from "@neckar-hub/typescript-react-query";
import type { GrantableRolesResponse, MemberListResponse } from "@neckar-hub/typescript-utils/openapi-types";
import type { MemberApi, MemberListParams } from "./memberApi";

/**
 * The page of the tenant's members that `params` names.
 */
export function useMembersQuery(api: MemberApi, params: MemberListParams): QueryResult<MemberListResponse> {
  return useQueryForTableData({
    queryKey: ["members", params],
    queryFn: () => api.listMembers(params),
  });
}

/**
 * The roles the signed-in member may hand to another member.
 */
export function useGrantableRolesQuery(api: MemberApi): QueryResult<GrantableRolesResponse> {
  return useQueryForStaticData({
    queryKey: ["members", "grantable-roles"],
    queryFn: () => api.listGrantableRoles(),
  });
}
