import type { TaskStatus } from "@neckar-hub/typescript-utils/openapi-types";

export interface TaskActionsEnabled {
  assign: boolean;
  start: boolean;
  complete: boolean;
  edit: boolean;
}

/**
 * The actions a task in `status` allows. Start, complete and edit follow `Task.start`, `Task.complete` and `Task.edit`, held
 * to them by `TaskActions.cases.json`; the page offers no assignment for a completed task.
 */
export function taskActionsEnabledIn(status: TaskStatus): TaskActionsEnabled {
  switch (status) {
    case "Open":
    case "Assigned":
      return { assign: true, start: true, complete: true, edit: true };
    case "InProgress":
      return { assign: true, start: false, complete: true, edit: true };
    case "Completed":
      return { assign: false, start: false, complete: false, edit: false };
    default:
      throw new Error(`Unexpected value in Switch Statement: status`);
  }
}
