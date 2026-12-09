import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UserLastName } from "./UserLastName";

describe("UserLastName", () => {
  it("falls back to NoValue when the user is null", () => {
    render(<UserLastName user={null} />);
    expect(screen.getByText("-")).toBeVisible();
  });
});
