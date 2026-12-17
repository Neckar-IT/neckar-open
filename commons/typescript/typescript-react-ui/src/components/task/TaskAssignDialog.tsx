import type { TaskUserView } from "@neckar-hub/typescript-utils/openapi-types";
import { useState } from "react";
import { z } from "zod";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { SelectIdFromListFormField } from "../forms/select-id-from-list-form-field";
import { FormDialog } from "../overlays/form-dialog";
import { renderTaskAssigneeOption, toTaskAssigneeOptions } from "./taskAssigneeSelectOptions";

const taskAssignSchema = z.object({
  assignee: z.string(),
});

interface TaskAssignDialogProps {
  onOpenChange: (open: boolean) => void;
  assigneeOptions: TaskUserView[];
  currentAssignee: string | null;
  /** `false` keeps the dialog open, see `useRunTaskAction`. */
  onAssign: (assignee: string) => Promise<boolean>;
  className?: string;
  "data-slot"?: string;
}

/** Asks for the employee a task goes to, preselecting the current assignee when the options hold them. */
export function TaskAssignDialog({
  onOpenChange,
  assigneeOptions,
  currentAssignee,
  onAssign,
  className,
  "data-slot": dataSlot = "task-assign-dialog",
}: TaskAssignDialogProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  // Taken at opening like the version; an assignee outside the options would stay invisible and be sent again unseen.
  const [assigneeAtOpening] = useState(currentAssignee);
  const preselected = assigneeOptions.some((option) => option.userId === assigneeAtOpening) ? assigneeAtOpening : null;

  return (
    <FormDialog
      data-slot={dataSlot}
      className={className}
      // The form reads its default values once; options that arrive later bring the preselection with a new form.
      key={preselected ?? "none"}
      onOpenChange={onOpenChange}
      formSchema={taskAssignSchema}
      defaultValues={preselected === null ? {} : { assignee: preselected }}
      textKeys={{ title: "task.assignDialog.title", submit: "task.actions.assign" }}
      onSubmit={async (values) => {
        // Assigning the same employee again would only replace who assigned when, and raise the version.
        if (values.assignee === assigneeAtOpening || (await onAssign(values.assignee))) onOpenChange(false);
      }}
    >
      <SelectIdFromListFormField
        formSchema={taskAssignSchema}
        fieldName="assignee"
        label={t("task.fields.assignee")}
        options={toTaskAssigneeOptions(assigneeOptions)}
        itemRenderer={renderTaskAssigneeOption}
        hideClearButton
      />
    </FormDialog>
  );
}
