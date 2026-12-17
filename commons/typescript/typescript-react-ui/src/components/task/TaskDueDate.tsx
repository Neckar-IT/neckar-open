import type { TaskTableEntry, TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { FormattedDate } from "../data-display/formatted-date";

/** The due date of a task, such as `27.10.2026`; a task without due date renders as `NoValue`. */
export const TaskDueDate = entityPropertyRenderer("task")<TaskView | TaskTableEntry>({
  displayName: "TaskDueDate",
  dataSlot: "task-due-date",
  render: ({ entity }) => (entity.dueDate === null ? null : <FormattedDate date={entity.dueDate} />),
});
