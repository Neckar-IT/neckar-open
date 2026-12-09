import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UserFirstName } from "./UserFirstName";

describe("UserFirstName", () => {
  it("falls back to NoValue when the user is null", () => {
    render(<UserFirstName user={null} />);
    expect(screen.getByText("-")).toBeVisible();
  });
});
