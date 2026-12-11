import type { TaskReference } from "@neckar-hub/typescript-utils/openapi-types";

/** The line form of `TaskReference.toString()` in Kotlin, such as `PvProject/4f1c…/workflowSteps[Statics]#status=Accepted`. */
export function formatTaskReference(reference: TaskReference): string {
  const root = `${reference.root.entityType}/${reference.root.entityId}`;
  const path = (reference.path ?? []).map((segment) =>
    segment.key == null ? `/${segment.property}` : `/${segment.property}[${segment.key}]`,
  );
  const state = reference.state == null ? "" : `#${reference.state.axis}=${reference.state.state}`;
  return root + path.join("") + state;
}
