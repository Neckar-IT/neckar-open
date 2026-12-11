import { resetQueriesExceptPrevented, useQueryClient } from "@neckar-hub/typescript-react-query";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { toast, withActionFailedToast } from "../feedback/toast";
import { useResolveVersionConflict, type VersionConflictResponse } from "../optimistic-locking/useResolveVersionConflict";

/**
 * The answers of a product route that assigns, starts or completes a task. Written here because the routes live in each
 * product; every product response of these routes is assignable to it.
 */
export type TaskActionResponse = { type: "good" } | VersionConflictResponse | { type: "bad/NotFound" };

interface RunnableTaskAction {
  label: string;
  done: string;
  send: () => Promise<TaskActionResponse>;
}

/**
 * Runs an action of a task. A version conflict offers only to reload, because the stored task may no longer allow the action.
 * Answers `false` when the request fails or the user cancels the conflict, so a dialog of the action stays open.
 */
export function useRunTaskAction(): (action: RunnableTaskAction) => Promise<boolean> {
  const { t } = useEmbeddedTranslation();
  const resolveVersionConflict = useResolveVersionConflict();
  const queryClient = useQueryClient();

  return async (action) => {
    // `withActionFailedToast` decides the feedback for a rejection or a throw of `send`, so neither escapes the click handler.
    const response = await withActionFailedToast(action.label, Promise.resolve().then(action.send)).catch(() => undefined);
    if (response === undefined) return false;
    switch (response.type) {
      case "good":
        toast.success(action.done);
        return true;
      case "bad/NotFound":
        toast.error(t("task.actions.notFound"));
        // The page leaves the deleted task, so no further click sends a request for it.
        void resetQueriesExceptPrevented(queryClient);
        return true;
      case "bad/VersionConflict": {
        const messages = {
          title: t("task.versionConflict.title"),
          description: t("task.versionConflict.description"),
          reload: t("task.versionConflict.reload"),
        };
        return (await resolveVersionConflict(response, { messages })) !== "Cancel";
      }
      default:
        throw new Error(`Unexpected value in Switch Statement: response.type`);
    }
  };
}
