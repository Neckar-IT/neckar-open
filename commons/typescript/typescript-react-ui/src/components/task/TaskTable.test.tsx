import { render, screen, within } from "@test/test-utils";
import { MemoryRouter } from "react-router";
import { describe, expect, it } from "vitest";
import { checkStaticsTask, openTask, toTaskTableEntry } from "./taskFixtures";
import { TaskTable } from "./TaskTable";

function renderTable(): void {
  render(
    <MemoryRouter>
      <TaskTable entries={[checkStaticsTask, openTask].map(toTaskTableEntry)} taskLink={(taskId) => `/tasks/${taskId}`} />
    </MemoryRouter>,
  );
}

describe("TaskTable", () => {
  it("shows title, creator, creation date, assignee and due date of a task", () => {
    renderTable();

    const row = screen.getAllByRole("row").find((candidate) => within(candidate).queryByText("Statik prüfen") !== null);
    expect(row).toHaveTextContent(/Statik prüfen.*Paul Projektleiter.*10\/19\/2026.*Anna Planer.*10\/27\/2026/);
  });

  it("shows the status as icon in front of the semibold title", () => {
    renderTable();

    const row = screen.getAllByRole("row").find((candidate) => within(candidate).queryByText("Statik prüfen") !== null);
    const title = within(row as HTMLElement).getByText("Statik prüfen");
    const display = title.closest(".font-semibold");
    expect(display?.firstElementChild).toHaveAttribute("data-slot", "badge");
    expect(display).toHaveTextContent("Assigned");
    expect(screen.queryByRole("columnheader", { name: "Status" })).not.toBeInTheDocument();
  });

  it("marks the empty assignee and due date of an open task", () => {
    renderTable();

    const row = screen.getAllByRole("row").find((candidate) => within(candidate).queryByText("Netzanmeldung vorbereiten") !== null);
    expect(within(row as HTMLElement).getAllByText("-")).toHaveLength(2);
  });

  it("makes the title column twice as wide as each other column", () => {
    renderTable();

    const widths = Array.from(document.querySelectorAll("col")).map((column) => Number.parseFloat(column.style.width));
    expect(widths.map((width) => Math.round(width * 6))).toEqual([200, 100, 100, 100, 100]);
  });

  it("links each row to the details page of its task", () => {
    renderTable();

    const links = screen.getAllByRole("link").map((link) => link.getAttribute("href"));
    expect(links).toContain(`/tasks/${checkStaticsTask.id}`);
  });
});
