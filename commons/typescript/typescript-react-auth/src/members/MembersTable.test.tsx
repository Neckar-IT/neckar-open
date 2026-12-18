import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactElement } from "react";
import { describe, expect, it, vi } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders, olga } from "../../tests/vitest/memberFixtures";
import { useMemberDataSliceControllerFromState } from "./MemberDataSliceController";
import { useMembersQuery } from "./memberQueries";
import { MembersTable } from "./MembersTable";

function Table({ api }: { api: ReturnType<typeof fakeMemberApi> }): ReactElement {
  const dataSliceController = useMemberDataSliceControllerFromState();
  const membersQuery = useMembersQuery(api, dataSliceController.params);
  return (
    <MembersTable
      api={api}
      membersQuery={membersQuery}
      dataSliceController={dataSliceController}
      roleLabels={["owner", "member"]}
      grantableRoles={["Member"]}
    />
  );
}

function renderTable(api: ReturnType<typeof fakeMemberApi>): void {
  render(
    <MemberTestProviders>
      <Table api={api} />
    </MemberTestProviders>,
  );
}

describe("MembersTable", () => {
  it("shows the display name the backend delivers and the role label as the product translates it", async () => {
    renderTable(fakeMemberApi([{ ...mara, displayName: "Dr. Mara Member" }]));

    expect((await screen.findAllByText("Dr. Mara Member")).length).toBeGreaterThan(0);
    expect(screen.getAllByText("Team member").length).toBeGreaterThan(0);
  });

  it("offers the row actions to a member and none to the owner", async () => {
    renderTable(fakeMemberApi([olga, mara]));
    expect((await screen.findAllByText("Olga Owner")).length).toBeGreaterThan(0);
    expect(within(screen.getByRole("row", { name: /Olga Owner/ })).queryByRole("button", { name: "Actions" })).toBeNull();
    expect(within(screen.getByRole("row", { name: /Mara Member/ })).getByRole("button", { name: "Actions" })).toBeVisible();
  });

  it("sorts by the column the user clicks", async () => {
    const api = fakeMemberApi();
    renderTable(api);
    const user = userEvent.setup();

    await screen.findAllByText("Mara Member");

    await user.click(within(screen.getByRole("columnheader", { name: /Email/ })).getByRole("button"));

    await vi.waitFor(() => expect(api.listMembers).toHaveBeenLastCalledWith(expect.objectContaining({ sortBy: "Email" })));
  });

  it("sends the free text the user types", async () => {
    const api = fakeMemberApi();
    renderTable(api);
    const user = userEvent.setup();

    await screen.findAllByText("Mara Member");

    await user.type(screen.getByRole("textbox", { name: "Search members" }), "mara");

    await vi.waitFor(() => expect(api.listMembers).toHaveBeenLastCalledWith(expect.objectContaining({ freeText: "mara" })));
  });

  it("sends the role the user picks, listed with the role text of the product", async () => {
    const api = fakeMemberApi();
    renderTable(api);
    const user = userEvent.setup();

    await screen.findAllByText("Mara Member");

    await user.click(screen.getByRole("button", { name: "Filters" }));
    await user.click(within(screen.getByRole("radiogroup", { name: "Role" })).getByRole("radio", { name: "Team member" }));

    await vi.waitFor(() => expect(api.listMembers).toHaveBeenLastCalledWith(expect.objectContaining({ roleLabel: "member" })));
  });
});
