import { SearchParamsTestingProvider } from "@neckar-hub/typescript-react-utils/search-params";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { fakeMemberApi, MemberTestProviders } from "../../tests/vitest/memberFixtures";
import { CoreCapability } from "../context/capabilities";
import { userWithCapabilities } from "../testSupport";
import { MembersOverviewPage } from "./MembersOverviewPage";

function renderPage(capabilities: string[]): ReturnType<typeof fakeMemberApi> {
  const api = fakeMemberApi();
  const User = userWithCapabilities(capabilities);
  render(
    <SearchParamsTestingProvider>
      <MemberTestProviders>
        <User>
          <MembersOverviewPage
            api={api}
            roleLabels={["owner", "member"]}
            actions={<button type="button">Invite</button>}
            invitations={<p>pending invitations</p>}
          />
        </User>
      </MemberTestProviders>
    </SearchParamsTestingProvider>,
  );
  return api;
}

describe("MembersOverviewPage", () => {
  it("lists the members with the slots of the product for a user holding core:manage-members", async () => {
    const api = renderPage([CoreCapability.ManageMembers]);

    expect((await screen.findAllByText("Mara Member")).length).toBeGreaterThan(0);
    expect(screen.getByRole("button", { name: "Invite" })).toBeVisible();
    expect(screen.getByText("pending invitations")).toBeVisible();
    expect(api.listMembers).toHaveBeenCalledOnce();
  });

  it.each([
    { capabilities: [CoreCapability.ManageMembers, CoreCapability.ManageTenant], offered: true },
    { capabilities: [CoreCapability.ManageMembers], offered: false },
  ])("offers the ownership transfer only to a user holding core:manage-tenant: $capabilities", async ({ capabilities, offered }) => {
    renderPage(capabilities);
    const user = userEvent.setup();

    await user.click((await screen.findAllByRole("button", { name: "Actions" }))[0]!);

    expect(screen.queryByRole("menuitem", { name: "Transfer ownership" }) !== null).toBe(offered);
  });

  it("tells a user without core:manage-members that the permission is missing and loads nothing", () => {
    const api = renderPage([]);

    expect(screen.getByText("You are not permitted to manage members.")).toBeVisible();
    expect(api.listMembers).not.toHaveBeenCalled();
  });
});
