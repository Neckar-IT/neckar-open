import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UserEmail } from "./UserEmail";

const user: UserDetails = {
  id: "00000000-0000-0000-0000-000000000001",
  firstName: "Ada",
  lastName: "Lovelace",
  loginName: "ada",
  email: "ada@neckar.it",
  avatarUrl: null,
  environment: [],
  tenant: null,
  capabilities: [],
  modules: [],
  roleLabel: null,
  fixedUser: false,
};

describe("UserEmail", () => {
  it("falls back to NoValue when email is null", () => {
    render(<UserEmail user={{ ...user, email: null }} />);
    expect(screen.queryByText("ada@neckar.it")).toBeNull();
    expect(screen.getByText("-")).toBeVisible();
  });
});
