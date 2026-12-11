import type { TaskUserView } from "@neckar-hub/typescript-utils/openapi-types";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { SelectIdFromListFormField } from "../forms/select-id-from-list-form-field";
import { TextInputFormField } from "../forms/text-input-form-field";
import { TextareaFormField } from "../forms/textarea-form-field";
import { DatePickerFormField } from "../inputs/date";
import { renderTaskAssigneeOption, toTaskAssigneeOptions } from "./taskAssigneeSelectOptions";
import { taskCreateRequestSchema } from "./taskCreateRequestSchema";

interface TaskCreateFormFieldsProps {
  /** The employees "Bearbeiter" offers; an empty choice leaves the task open. */
  assigneeOptions: TaskUserView[];
}

/** The fields of the form "Neue Aufgabe": title, description, due date and optionally the assignee. */
export function TaskCreateFormFields({ assigneeOptions }: TaskCreateFormFieldsProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();

  return (
    <>
      {/* No `maxLength`: it would cut off the surrounding spaces of a 200-character title, which the server trims. */}
      <TextInputFormField formSchema={taskCreateRequestSchema} fieldName="title" label={t("task.fields.title")} />
      <TextareaFormField formSchema={taskCreateRequestSchema} fieldName="description" label={t("task.fields.description")} rows={4} />
      <DatePickerFormField formSchema={taskCreateRequestSchema} fieldName="dueDate" label={t("task.fields.dueOn")} />
      <SelectIdFromListFormField
        formSchema={taskCreateRequestSchema}
        fieldName="assignee"
        label={t("task.fields.assignee")}
        options={toTaskAssigneeOptions(assigneeOptions)}
        itemRenderer={renderTaskAssigneeOption}
      />
    </>
  );
}
