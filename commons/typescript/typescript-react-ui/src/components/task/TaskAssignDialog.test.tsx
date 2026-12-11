import { render, screen, waitFor, within } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { TaskAssignDialog } from "./TaskAssignDialog";
import { annaPlaner, taskAssigneeOptions } from "./taskFixtures";

describe("TaskAssignDialog", () => {
  it("preselects the assignee at opening once the options arrive", () => {
    const dialog = (options: typeof taskAssigneeOptions) => (
      <TaskAssignDialog onOpenChange={vi.fn()} assigneeOptions={options} currentAssignee={annaPlaner.userId} onAssign={vi.fn()} />
    );
    const { rerender } = render(dialog([]));

    rerender(dialog(taskAssigneeOptions));

    expect(within(screen.getByRole("dialog")).getByRole("combobox")).toHaveTextContent(annaPlaner.displayName);
  });

  it("sends nothing for the assignee at opening, also when the options arrive after the opening", async () => {
    const onAssign = vi.fn<(assignee: string) => Promise<boolean>>();
    const onOpenChange = vi.fn();
    const user = userEvent.setup();
    const dialog = (options: typeof taskAssigneeOptions) => (
      <TaskAssignDialog onOpenChange={onOpenChange} assigneeOptions={options} currentAssignee={annaPlaner.userId} onAssign={onAssign} />
    );
    const { rerender } = render(dialog([]));

    rerender(dialog(taskAssigneeOptions));
    await user.click(within(screen.getByRole("dialog")).getByRole("combobox"));
    await user.click(await screen.findByRole("option", { name: annaPlaner.displayName }));
    await user.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Assign" }));

    await waitFor(() => expect(onOpenChange).toHaveBeenCalledWith(false));
    expect(onAssign).not.toHaveBeenCalled();
  });
});
