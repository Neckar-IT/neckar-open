import { DialogRegistry } from "@neckar-hub/typescript-react-ui/overlays";
import type { InvitationRole, MemberView } from "@neckar-hub/typescript-utils/openapi-types";
import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders } from "../../tests/vitest/memberFixtures";
import { MemberActions } from "./MemberActions";

const everyRole: InvitationRole[] = ["Admin", "Member", "Viewer"];

async function renderAndOpenMenu(options: { onTransferOwnership?: (member: MemberView) => void } = {}): Promise<UserEvent> {
  const user = userEvent.setup();
  render(
    <MemberTestProviders>
      <MemberActions api={fakeMemberApi()} member={mara} grantableRoles={everyRole} onTransferOwnership={options.onTransferOwnership} />
      <DialogRegistry />
    </MemberTestProviders>,
  );
  await user.click(screen.getByRole("button", { name: "Actions" }));
  return user;
}

describe("MemberActions", () => {
  it("offers one role change per role and the removal last, without onTransferOwnership no transfer", async () => {
    await renderAndOpenMenu();

    const items = screen.getAllByRole("menuitem").map((item) => item.textContent);
    expect(items).toHaveLength(everyRole.length + 1);
    expect(items.at(-1)).toBe("Remove");
  });

  it("hands the member to onTransferOwnership", async () => {
    const onTransferOwnership = vi.fn();
    const user = await renderAndOpenMenu({ onTransferOwnership });

    await user.click(screen.getByRole("menuitem", { name: "Transfer ownership" }));

    expect(onTransferOwnership).toHaveBeenCalledExactlyOnceWith(mara);
  });

  it("opens the remove dialog of the member", async () => {
    const user = await renderAndOpenMenu();

    await user.click(screen.getByRole("menuitem", { name: "Remove" }));

    expect(await screen.findByText("The member is removed from the tenant.")).toBeVisible();
  });
});
