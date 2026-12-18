import { QueryClientForTest, useQueryPrimitive } from "@neckar-hub/typescript-react-query";
import { renderHook, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara } from "../../tests/vitest/memberFixtures";
import { getMeQueryKey } from "../hooks/useGetMeQuery";
import { useMemberRemoveMutation, useMemberRoleChangeMutation, useOwnershipTransferMutation } from "./memberMutations";
import { useMembersQuery } from "./memberQueries";

describe("useMemberRoleChangeMutation", () => {
  it("sends the role change and reloads the members when the member is already removed", async () => {
    const api = fakeMemberApi();
    api.changeMemberRole.mockResolvedValue({ type: "bad/NotFound" });
    const { result } = renderHook(() => ({ members: useMembersQuery(api, {}), roleChange: useMemberRoleChangeMutation(api) }), {
      wrapper: QueryClientForTest,
    });
    await waitFor(() => expect(api.listMembers).toHaveBeenCalledOnce());

    result.current.roleChange.mutate({ userId: mara.userId, request: { role: "Admin" } });

    await waitFor(() => expect(api.listMembers).toHaveBeenCalledTimes(2));
    expect(api.changeMemberRole).toHaveBeenCalledExactlyOnceWith(mara.userId, { role: "Admin" });
  });
});

describe("useMemberRemoveMutation", () => {
  it("sends the removal and reloads the members when the member is already removed", async () => {
    const api = fakeMemberApi();
    api.removeMember.mockResolvedValue({ type: "bad/NotFound" });
    const { result } = renderHook(() => ({ members: useMembersQuery(api, {}), removal: useMemberRemoveMutation(api) }), {
      wrapper: QueryClientForTest,
    });
    await waitFor(() => expect(api.listMembers).toHaveBeenCalledOnce());

    result.current.removal.mutate(mara.userId);

    await waitFor(() => expect(api.listMembers).toHaveBeenCalledTimes(2));
    expect(api.removeMember).toHaveBeenCalledExactlyOnceWith(mara.userId);
  });
});

describe("useOwnershipTransferMutation", () => {
  it("sends the transfer and reloads the members and the session the mutations leave alone", async () => {
    const api = fakeMemberApi();
    api.transferOwnership.mockResolvedValue({ type: "good", data: { ...mara, roleLabel: "owner", isOwner: true } });
    const getMe = vi.fn().mockResolvedValue({});
    const { result } = renderHook(
      () => ({
        members: useMembersQuery(api, {}),
        me: useQueryPrimitive({ queryKey: getMeQueryKey, queryFn: getMe, meta: { preventBeingResetByMutations: true } }),
        transfer: useOwnershipTransferMutation(api),
      }),
      { wrapper: QueryClientForTest },
    );
    await waitFor(() => expect(api.listMembers).toHaveBeenCalledOnce());
    await waitFor(() => expect(getMe).toHaveBeenCalledOnce());

    result.current.transfer.mutate({ newOwnerUserId: mara.userId });

    await waitFor(() => expect(api.listMembers).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(getMe).toHaveBeenCalledTimes(2));
    expect(api.transferOwnership).toHaveBeenCalledExactlyOnceWith({ newOwnerUserId: mara.userId });
  });
});
