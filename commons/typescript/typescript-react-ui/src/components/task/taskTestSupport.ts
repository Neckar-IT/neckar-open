import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { expect } from "vitest";
import de from "../../localization/de.json";
import type { TaskActionsEnabled } from "./taskActionsEnabledIn";

export {
  annaPlaner,
  checkStaticsTask,
  completedCheckStaticsTask,
  newCheckStaticsTemplate,
  openTask,
  paulProjektleiter,
  startedCheckStaticsTask,
  taskAssigneeOptions,
  taskTableEntries,
  toTaskTableEntry,
} from "./taskFixtures";

/** An action `TaskDetails` offers as button; "Bearbeiten" is a link. */
export type TaskActionName = Exclude<keyof TaskActionsEnabled, "edit">;

/** The button of an action of `TaskDetails`, found by its German label; "Zuweisen" is the assignee in the meta row. */
export function taskActionButton(action: TaskActionName): HTMLElement {
  return screen.getByRole("button", { name: de.task.actions[action] });
}

/** Answers the version conflict of a task action with its only resolution and waits until the dialog is gone. */
export async function reloadTaskAfterVersionConflict(): Promise<void> {
  const conflict = await screen.findByRole("alertdialog");
  fireEvent.click(within(conflict).getByRole("button", { name: de.task.versionConflict.reload }));
  await waitFor(() => expect(screen.queryByRole("alertdialog")).toBeNull());
}
