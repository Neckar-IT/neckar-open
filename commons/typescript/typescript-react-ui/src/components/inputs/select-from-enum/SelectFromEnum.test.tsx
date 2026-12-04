/**
 * Imports
 */

import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { SelectFromEnum } from "./SelectFromEnum";

/**
 * Tests
 */

const Fruit = {
  Apple: "Apple",
  Pear: "Pear",
} as const;

async function openSelect(selectableValues?: readonly string[]) {
  const user = userEvent.setup();
  render(<SelectFromEnum enumObject={Fruit} value={null} onChange={vi.fn()} selectableValues={selectableValues} />);
  await user.click(screen.getByRole("combobox"));
}

describe("SelectFromEnum", () => {
  it("disables every value outside selectableValues", async () => {
    await openSelect([Fruit.Pear]);

    expect(screen.getByRole("option", { name: "enums.Apple" })).toHaveAttribute("aria-disabled", "true");
    expect(screen.getByRole("option", { name: "enums.Pear" })).not.toHaveAttribute("aria-disabled");
  });

  it("offers every value without selectableValues", async () => {
    await openSelect();

    expect(screen.getByRole("option", { name: "enums.Apple" })).not.toHaveAttribute("aria-disabled");
    expect(screen.getByRole("option", { name: "enums.Pear" })).not.toHaveAttribute("aria-disabled");
  });
});
