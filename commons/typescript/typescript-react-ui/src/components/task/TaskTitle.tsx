import type { TaskTableEntry, TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { HighlightText } from "../text/highlight-text";

/** The title of a task, such as `Statik prüfen`. */
export const TaskTitle = entityPropertyRenderer("task")<TaskView | TaskTableEntry>({
  displayName: "TaskTitle",
  dataSlot: "task-title",
  render: ({ entity }) => <HighlightText text={entity.title} />,
});
