import type { TaskReference } from "@neckar-hub/typescript-utils/openapi-types";
import { entityPropertyRenderer } from "../data-display/entity-property-renderer";
import { IdentifierText } from "../text/identifier-text";
import { formatTaskReference } from "./formatTaskReference";

/** A reference of a task in its line form, such as `PvProject/4f1c…/workflowSteps[Statics]`. */
export const TaskReferenceLine = entityPropertyRenderer("taskReference")<TaskReference>({
  displayName: "TaskReferenceLine",
  dataSlot: "task-reference-line",
  render: ({ entity }) => <IdentifierText value={formatTaskReference(entity)} />,
});
