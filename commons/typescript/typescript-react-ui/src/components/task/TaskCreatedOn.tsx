import type { TaskTableEntry, TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { FormattedDate } from "../data-display/formatted-date";

/** The day a task was created, in the time zone of the browser, such as `19.10.2026`. */
export const TaskCreatedOn = entityPropertyRenderer("task")<TaskView | TaskTableEntry>({
  displayName: "TaskCreatedOn",
  dataSlot: "task-created-on",
  render: ({ entity }) => <FormattedDate date={new Date(entity.created.at)} />,
});
