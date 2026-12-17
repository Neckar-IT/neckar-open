import type { TaskUserView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { HighlightText } from "../text/highlight-text";

/** The name of a user acting on a task or assigned to it, such as `Anna Planer`; `null` renders as `NoValue`. */
export const TaskUserDisplayName = entityPropertyRenderer("taskUser")<TaskUserView>({
  displayName: "TaskUserDisplayName",
  dataSlot: "task-user-display-name",
  render: ({ entity }) => <HighlightText text={entity.displayName} />,
});
