import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { TextInputFormField } from "../forms/text-input-form-field";
import { TextareaFormField } from "../forms/textarea-form-field";
import { DatePickerFormField } from "../inputs/date";
import { taskUpsertRequestSchema } from "./taskUpsertRequestSchema";

/** The fields of the form of a new and of a stored task: title, description and due date. */
export function TaskUpsertFormFields(): React.ReactElement {
  const { t } = useEmbeddedTranslation();

  return (
    <>
      {/* No `maxLength`: it would cut off the surrounding spaces of a 200-character title. */}
      <TextInputFormField formSchema={taskUpsertRequestSchema} fieldName="title" label={t("task.fields.title")} />
      <TextareaFormField formSchema={taskUpsertRequestSchema} fieldName="description" label={t("task.fields.description")} rows={4} />
      <DatePickerFormField formSchema={taskUpsertRequestSchema} fieldName="dueDate" label={t("task.fields.dueOn")} />
    </>
  );
}
