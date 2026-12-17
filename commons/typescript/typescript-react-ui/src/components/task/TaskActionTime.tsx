import type { TaskActionView } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { FormattedDateTime } from "../data-display/formatted-date-time";

/** The time of an action on a task, such as `19.10.2026, 10:30`. */
export const TaskActionTime = entityPropertyRenderer("taskAction")<TaskActionView>({
  displayName: "TaskActionTime",
  dataSlot: "task-action-time",
  render: ({ entity }) => <FormattedDateTime date={entity.at} />,
});
