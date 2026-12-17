import type { TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { TranslateEmbedded } from "../../localization/TranslateEmbedded";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { TaskUserDisplayName } from "./TaskUserDisplayName";

/** The assignee of a task, such as `Anna Planer`, or "Nicht zugewiesen" for a task nobody took yet. */
export const TaskAssignee = entityPropertyRenderer("task")<TaskView>({
  displayName: "TaskAssignee",
  dataSlot: "task-assignee",
  render: ({ entity }) =>
    entity.assignment === null ? (
      <span className="text-muted-foreground">
        <TranslateEmbedded textKey="task.details.unassigned" />
      </span>
    ) : (
      <TaskUserDisplayName taskUser={entity.assignment.assignee} />
    ),
});
