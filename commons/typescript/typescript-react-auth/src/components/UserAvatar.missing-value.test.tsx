import { I18nProvider } from "@neckar-hub/typescript-react-i18n";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UserAvatar } from "./UserAvatar";

const user: UserDetails = {
  id: "00000000-0000-0000-0000-000000000001",
  firstName: "Ada",
  lastName: "Lovelace",
  loginName: "ada",
  email: "ada@neckar.it",
  avatarUrl: "https://example.com/ada.png",
  environment: [],
  tenant: null,
  capabilities: [],
  modules: [],
  roleLabel: null,
  fixedUser: false,
};

describe("UserAvatar", () => {
  it("falls back to NoValue when the user is null", () => {
    render(<UserAvatar user={null} />);
    expect(screen.getByText("-")).toBeVisible();
  });

  it("shows the initials of first and last name and no image when avatarUrl is null", () => {
    render(
      <I18nProvider>
        <UserAvatar user={{ ...user, avatarUrl: null }} />
      </I18nProvider>,
    );
    expect(screen.getByText("AL")).toBeVisible();
    expect(screen.queryByRole("img")).toBeNull();
  });
});
