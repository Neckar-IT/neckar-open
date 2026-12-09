import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UserNameEmail } from "./UserNameEmail";

describe("UserNameEmail", () => {
  it("falls back to NoValue when the user is null", () => {
    render(<UserNameEmail user={null} />);
    expect(screen.getByText("-")).toBeVisible();
  });
});
