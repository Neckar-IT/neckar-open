import type { TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { HighlightText } from "../text/highlight-text";

/** The description of a task with its line breaks; a task without description renders as `NoValue`. */
export const TaskDescription = entityPropertyRenderer("task")<TaskView>({
  displayName: "TaskDescription",
  dataSlot: "task-description",
  render: ({ entity }) => (entity.description === null ? null : <HighlightText text={entity.description} multiline />),
});
