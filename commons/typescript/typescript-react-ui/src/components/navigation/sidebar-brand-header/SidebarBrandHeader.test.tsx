import { MemoryRouter } from "@neckar-hub/typescript-react-router";
import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { BookOpenIcon } from "lucide-react";
import { afterEach, describe, expect, it } from "vitest";
import { SidebarProvider, useSidebar } from "../../primitives/sidebar";
import { SidebarBrandHeader } from "./SidebarBrandHeader";

const desktopWidth = 1024;
const mobileWidth = 500;

function SidebarState(): React.ReactElement {
  const { openMobile, setOpenMobile } = useSidebar();
  return (
    <>
      <output aria-label="sidebar state">{openMobile ? "open" : "closed"}</output>
      <button type="button" onClick={() => setOpenMobile(true)}>
        Open menu
      </button>
    </>
  );
}

function renderHeader(header: React.ReactElement): void {
  render(
    <MemoryRouter initialEntries={["/customers"]}>
      <SidebarProvider>
        {header}
        <SidebarState />
      </SidebarProvider>
    </MemoryRouter>,
  );
}

describe("SidebarBrandHeader", () => {
  afterEach(() => {
    window.innerWidth = desktopWidth;
  });

  it("links icon and name to the start page", () => {
    renderHeader(<SidebarBrandHeader icon={<BookOpenIcon data-testid="brand-icon" />} name="Patterns" />);

    const link = screen.getByRole("link", { name: "Patterns" });
    expect(link).toHaveAttribute("href", "/");
    expect(link).toContainElement(screen.getByTestId("brand-icon"));
    expect(screen.queryByRole("button", { name: "Close menu" })).not.toBeInTheDocument();
  });

  it("shows the icon alone without a name", () => {
    renderHeader(<SidebarBrandHeader icon={<img alt="TurboAngebot" src="/logo.svg" />} />);

    const link = screen.getByRole("link", { name: "TurboAngebot" });
    expect(link).toHaveTextContent("");
  });

  it("closes the open mobile sidebar with its close button", async () => {
    window.innerWidth = mobileWidth;
    renderHeader(<SidebarBrandHeader icon={<BookOpenIcon />} name="Patterns" />);
    await userEvent.click(screen.getByRole("button", { name: "Open menu" }));
    expect(screen.getByLabelText("sidebar state")).toHaveTextContent("open");

    await userEvent.click(screen.getByRole("button", { name: "Close menu" }));

    expect(screen.getByLabelText("sidebar state")).toHaveTextContent("closed");
  });
});
