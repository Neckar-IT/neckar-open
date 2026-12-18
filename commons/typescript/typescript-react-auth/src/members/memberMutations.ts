import { useMutation, useQueryClient } from "@neckar-hub/typescript-react-query";
import type { ChangeMemberRoleRequest, TransferOwnershipRequest } from "@neckar-hub/typescript-utils/openapi-types";
import { getMeQueryKey } from "../hooks/useGetMeQuery";
import type { MemberApi } from "./memberApi";

/**
 * A refusal proving the page stale resets the queries: the page then shows the state that refused the role change.
 */
export function useMemberRoleChangeMutation(api: MemberApi) {
  return useMutation({
    mutationFn: async ({ userId, request }: { userId: string; request: ChangeMemberRoleRequest }) => api.changeMemberRole(userId, request),
    meta: { resetQueriesOnBadResponses: ["bad/NotFound"] },
  });
}

/**
 * A refusal proving the page stale resets the queries: the page then shows the state that refused the remove.
 */
export function useMemberRemoveMutation(api: MemberApi) {
  return useMutation({
    mutationFn: async (userId: string) => api.removeMember(userId),
    meta: { resetQueriesOnBadResponses: ["bad/NotFound"] },
  });
}

/**
 * A refusal proving the page stale resets the queries: the page then shows the state that refused the transfer.
 * After a transfer the session reloads as well: the caller is Admin and lost `core:manage-tenant`.
 */
export function useOwnershipTransferMutation(api: MemberApi) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (request: TransferOwnershipRequest) => api.transferOwnership(request),
    meta: { resetQueriesOnBadResponses: ["bad/NotFound"] },
    onSuccess: async (response) => {
      if (response.type === "good") {
        await queryClient.invalidateQueries({ queryKey: getMeQueryKey });
      }
    },
  });
}
