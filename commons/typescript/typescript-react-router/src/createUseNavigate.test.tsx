/**
 * Imports
 */

import { act, render, screen } from "@testing-library/react";
import type { ReactElement } from "react";
import { MemoryRouter, Route, Routes, useLocation } from "react-router";
import { describe, expect, it } from "vitest";
import { createUseNavigate } from "./createUseNavigate";
import { createUseNavigateBack } from "./createUseNavigateBack";
import type { NoParams } from "./types";

/**
 * Tests
 */

type TestRoutes = { "/a": NoParams; "/b": NoParams; "/c": NoParams };

const useTypedNavigate = createUseNavigate<TestRoutes>();
const useNavigateBack = createUseNavigateBack();

function Probe(): ReactElement {
  const typedNavigate = useTypedNavigate();
  const back = useNavigateBack();
  return (
    <>
      <output>{useLocation().pathname}</output>
      <button onClick={() => typedNavigate({ to: "/c" })} type="button">
        push
      </button>
      <button onClick={() => typedNavigate({ to: "/c", replace: true })} type="button">
        replace
      </button>
      <button onClick={back} type="button">
        back
      </button>
    </>
  );
}

function renderAt(entries: string[]): void {
  render(
    <MemoryRouter initialEntries={entries} initialIndex={entries.length - 1}>
      <Routes>
        <Route element={<Probe />} path="*" />
      </Routes>
    </MemoryRouter>,
  );
}

async function click(name: string): Promise<void> {
  await act(async () => screen.getByRole("button", { name }).click());
}

describe("createUseNavigate", () => {
  it("adds an entry to the history", async () => {
    renderAt(["/a", "/b"]);

    await click("push");
    await click("back");

    expect(screen.getByRole("status").textContent).toBe("/b");
  });

  it("replaces the current entry with replace", async () => {
    renderAt(["/a", "/b"]);

    await click("replace");
    await click("back");

    expect(screen.getByRole("status").textContent).toBe("/a");
  });
});
