import type { Action } from "@neckar-hub/typescript-react-ui/actions";
import type { InvitationRole } from "@neckar-hub/typescript-utils/openapi-types";
import { renderHook, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders } from "../../../tests/vitest/memberFixtures";
import type * as Mutations from "../memberMutations";

const toastError = vi.fn();
const toastSuccess = vi.fn();
const actionFailedLabels = vi.fn();
vi.mock("@neckar-hub/typescript-react-ui/feedback", async (importOriginal) => ({
  ...(await importOriginal<Record<string, unknown>>()),
  toast: { error: (message: string) => toastError(message), success: (message: string) => toastSuccess(message) },
  withActionFailedToast: (actionLabel: string, mutation: Promise<unknown>) =>
    mutation.catch(() => {
      actionFailedLabels(actionLabel);
      return new Promise(() => {});
    }),
}));

const changeRoleMutation = vi.fn<ReturnType<typeof Mutations.useMemberRoleChangeMutation>["mutateAsync"]>();
let changeRolePending = false;
vi.mock("../memberMutations", () => ({
  useMemberRoleChangeMutation: () => ({ mutateAsync: changeRoleMutation, isPending: changeRolePending }),
}));

import { useMemberRoleChangeAction } from "./useMemberRoleChangeAction";

const everyRole: InvitationRole[] = ["Admin", "Member", "Viewer"];

function renderActions(grantableRoles: InvitationRole[] = everyRole): Action[] {
  return renderHook(() => useMemberRoleChangeAction(fakeMemberApi(), mara, grantableRoles), { wrapper: MemberTestProviders }).result
    .current;
}

describe("useMemberRoleChangeAction", () => {
  beforeEach(() => {
    toastError.mockReset();
    toastSuccess.mockReset();
    actionFailedLabels.mockReset();
    changeRoleMutation.mockReset();
    changeRolePending = false;
  });

  it("offers one action per role", () => {
    expect(renderActions().map((action) => action.label)).toEqual([
      "Change role to Administrator",
      "Change role to Member",
      "Change role to Viewer",
    ]);
  });

  it("disables every role the signed-in member may not grant", () => {
    expect(renderActions(["Member", "Viewer"]).map((action) => action.disabled)).toEqual([true, false, false]);
  });

  it("changes the role of the member and toasts the changed message", async () => {
    changeRoleMutation.mockResolvedValue({ type: "good", data: { ...mara, roleLabel: "admin" } });

    renderActions()[0]!.onTrigger();

    await waitFor(() => expect(toastSuccess).toHaveBeenCalledWith("The role was changed."));
    expect(changeRoleMutation).toHaveBeenCalledExactlyOnceWith({ userId: mara.userId, request: { role: "Admin" } });
  });

  it.each([
    { type: "bad/NotFound", message: "Member not found." },
    { type: "bad/CannotModifySelf", message: "You cannot change your own role." },
    { type: "bad/CannotModifyOwner", message: "The role of the owner cannot be changed." },
    { type: "bad/Forbidden", message: "You are not permitted to make this role change." },
  ] as const)("toasts the message of $type", async ({ type, message }) => {
    changeRoleMutation.mockResolvedValue({ type });

    renderActions()[2]!.onTrigger();

    await waitFor(() => expect(toastError).toHaveBeenCalledWith(message));
  });

  it("names the role change in the failure toast of a rejected change", async () => {
    changeRoleMutation.mockRejectedValueOnce(new Error("Service unavailable"));

    renderActions()[1]!.onTrigger();

    await waitFor(() => expect(actionFailedLabels).toHaveBeenCalledExactlyOnceWith("Change role to Member"));
    expect(toastSuccess).not.toHaveBeenCalled();
    expect(toastError).not.toHaveBeenCalled();
  });

  it("is loading only while a role change runs", () => {
    expect(renderActions().map((action) => action.loading)).toEqual([false, false, false]);

    changeRolePending = true;

    expect(renderActions().map((action) => action.loading)).toEqual([true, true, true]);
  });
});
