import type { TaskTableEntry, TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { TranslateEmbedded } from "../../localization/TranslateEmbedded";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { TaskStatusBadge } from "./TaskStatusBadge";
import { TaskTitle } from "./TaskTitle";

/** The status of a task as icon with its text as tooltip, followed by the title. */
export const TaskDisplay = entityPropertyRenderer("task")<TaskView | TaskTableEntry>({
  displayName: "TaskDisplay",
  dataSlot: "task-display",
  baseClassName: "inline-flex items-center gap-2",
  render: ({ entity }) => (
    <>
      <TaskStatusBadge status={entity.status} />
      {/* The icon badge shows its text only as `title`, which a screen reader does not read. */}
      <span className="sr-only">
        <TranslateEmbedded textKey={`task.status.${entity.status}`} />
      </span>
      <TaskTitle task={entity} />
    </>
  ),
});
