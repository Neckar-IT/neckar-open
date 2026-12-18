import { httpFailure } from "@neckar-hub/typescript-react-query/test-support";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders } from "../../../../tests/vitest/memberFixtures";

const toastError = vi.fn();
const toastSuccess = vi.fn();
vi.mock("@neckar-hub/typescript-react-ui/feedback", async (importOriginal) => ({
  ...(await importOriginal<Record<string, unknown>>()),
  toast: { error: (message: string) => toastError(message), success: (message: string) => toastSuccess(message) },
}));

import { MemberRemoveDialog } from "./MemberRemoveDialog";

function renderDialog(api: ReturnType<typeof fakeMemberApi>, onOpenChange: (open: boolean) => void = vi.fn()): void {
  render(
    <MemberTestProviders>
      <MemberRemoveDialog api={api} member={{ ...mara, displayName: "Dr. Mara Member" }} onOpenChange={onOpenChange} />
    </MemberTestProviders>,
  );
}

describe("MemberRemoveDialog", () => {
  beforeEach(() => {
    toastError.mockReset();
    toastSuccess.mockReset();
  });

  it("names the member by the display name in the title and states the irreversibility in a paragraph outside it", () => {
    renderDialog(fakeMemberApi());

    expect(screen.getByRole("heading")).toHaveTextContent("Remove memberDr. Mara Member");
    expect(screen.getByText("This action cannot be undone.").tagName).toBe("P");
    expect(screen.getByRole("alertdialog")).toHaveAccessibleDescription("The member is removed from the tenant.");
  });

  it("removes the member, toasts the removed message and closes", async () => {
    const api = fakeMemberApi();
    api.removeMember.mockResolvedValue({ type: "good" });
    const onOpenChange = vi.fn();
    renderDialog(api, onOpenChange);

    fireEvent.click(screen.getByRole("button", { name: "Remove member" }));

    await waitFor(() => expect(toastSuccess).toHaveBeenCalledWith("The member was removed."));
    expect(api.removeMember).toHaveBeenCalledExactlyOnceWith(mara.userId);
    expect(onOpenChange).toHaveBeenCalledExactlyOnceWith(false);
  });

  it.each([
    { type: "bad/NotFound", message: "Member not found." },
    { type: "bad/CannotRemoveSelf", message: "You cannot remove your own account." },
    { type: "bad/CannotRemoveOwner", message: "The owner cannot be removed." },
    { type: "bad/Forbidden", message: "You are not permitted to remove this member." },
  ] as const)("toasts the message of $type and closes", async ({ type, message }) => {
    const api = fakeMemberApi();
    api.removeMember.mockResolvedValue({ type });
    const onOpenChange = vi.fn();
    renderDialog(api, onOpenChange);

    fireEvent.click(screen.getByRole("button", { name: "Remove member" }));

    await waitFor(() => expect(toastError).toHaveBeenCalledWith(message));
    expect(onOpenChange).toHaveBeenCalledExactlyOnceWith(false);
  });

  it("keeps the dialog open when the removal fails without an answer", async () => {
    const api = fakeMemberApi();
    api.removeMember.mockRejectedValue(httpFailure());
    const onOpenChange = vi.fn();
    renderDialog(api, onOpenChange);

    fireEvent.click(screen.getByRole("button", { name: "Remove member" }));

    await waitFor(() => expect(api.removeMember).toHaveBeenCalledOnce());
    expect(onOpenChange).not.toHaveBeenCalled();
  });
});
