import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders } from "../../tests/vitest/memberFixtures";

const toastError = vi.fn();
const toastSuccess = vi.fn();
vi.mock("@neckar-hub/typescript-react-ui/feedback", async (importOriginal) => ({
  ...(await importOriginal<Record<string, unknown>>()),
  toast: { error: (message: string) => toastError(message), success: (message: string) => toastSuccess(message) },
}));

import { TransferOwnershipDialog } from "./TransferOwnershipDialog";

function renderDialog(api: ReturnType<typeof fakeMemberApi>, onOpenChange: (open: boolean) => void = vi.fn()): void {
  render(
    <MemberTestProviders>
      <TransferOwnershipDialog api={api} member={{ ...mara, displayName: "Dr. Mara Member" }} onOpenChange={onOpenChange} />
    </MemberTestProviders>,
  );
}

describe("TransferOwnershipDialog", () => {
  beforeEach(() => {
    toastError.mockReset();
    toastSuccess.mockReset();
  });

  it("names the member by display name in the title", () => {
    renderDialog(fakeMemberApi());

    expect(screen.getByRole("heading")).toHaveTextContent("Transfer ownershipDr. Mara Member");
    expect(screen.getByRole("alertdialog")).toHaveAccessibleDescription(
      "The member becomes the owner of the tenant. You become an administrator and keep your access.",
    );
  });

  it("transfers the owner role, toasts the transferred message and closes", async () => {
    const api = fakeMemberApi();
    api.transferOwnership.mockResolvedValue({ type: "good", data: { ...mara, roleLabel: "owner", isOwner: true } });
    const onOpenChange = vi.fn();
    renderDialog(api, onOpenChange);

    fireEvent.click(screen.getByRole("button", { name: "Transfer ownership" }));

    await waitFor(() => expect(toastSuccess).toHaveBeenCalledWith("Ownership was transferred."));
    expect(api.transferOwnership).toHaveBeenCalledExactlyOnceWith({ newOwnerUserId: mara.userId });
    expect(onOpenChange).toHaveBeenCalledExactlyOnceWith(false);
  });

  it.each([
    { type: "bad/NotFound", message: "Member not found." },
    { type: "bad/AlreadyOwner", message: "The member already is the owner." },
  ] as const)("toasts the message of $type and closes", async ({ type, message }) => {
    const api = fakeMemberApi();
    api.transferOwnership.mockResolvedValue({ type });
    const onOpenChange = vi.fn();
    renderDialog(api, onOpenChange);

    fireEvent.click(screen.getByRole("button", { name: "Transfer ownership" }));

    await waitFor(() => expect(toastError).toHaveBeenCalledWith(message));
    expect(onOpenChange).toHaveBeenCalledExactlyOnceWith(false);
  });
});
