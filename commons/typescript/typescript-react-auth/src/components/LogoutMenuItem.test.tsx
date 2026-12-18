import { I18nProvider } from "@neckar-hub/typescript-react-i18n";
import { DropdownMenu, DropdownMenuContent, DropdownMenuTrigger } from "@neckar-hub/typescript-react-ui/actions";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { userWithCapabilities } from "../testSupport";
import { LogoutMenuItem } from "./LogoutMenuItem";

async function renderOpenMenu(logout: () => void): Promise<void> {
  const User = userWithCapabilities([]);
  render(
    <I18nProvider>
      <User>
        <DropdownMenu>
          <DropdownMenuTrigger>menu</DropdownMenuTrigger>
          <DropdownMenuContent>
            <LogoutMenuItem logout={logout} isPending={false} />
          </DropdownMenuContent>
        </DropdownMenu>
      </User>
    </I18nProvider>,
  );
  await userEvent.click(screen.getByRole("button", { name: "menu" }));
}

describe("LogoutMenuItem", () => {
  it("logs out a signed-in user", async () => {
    const logout = vi.fn();
    await renderOpenMenu(logout);

    await userEvent.click(screen.getByRole("menuitem", { name: "Log out" }));

    expect(logout).toHaveBeenCalledOnce();
  });
});
