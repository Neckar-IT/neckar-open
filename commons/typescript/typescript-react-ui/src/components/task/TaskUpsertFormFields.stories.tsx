import type { TaskUpsertSource } from "@neckar-hub/typescript-utils/openapi-types";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { useForm } from "react-hook-form";
import { FormCard, FormCardContent } from "../forms/form";
import { checkStaticsTask, newCheckStaticsTemplate } from "./taskFixtures";
import { TaskUpsertFormFields } from "./TaskUpsertFormFields";
import { toTaskUpsertDefaults } from "./taskUpsertRequestSchema";
import { useTaskUpsertFormResolver } from "./useTaskUpsertFormResolver";

const meta = {
  title: "Task / TaskUpsertFormFields",
  component: TaskUpsertFormFields,
} satisfies Meta;

export default meta;

function UpsertFormCard({ source }: { source: TaskUpsertSource }): React.ReactElement {
  const form = useForm({ mode: "onTouched", resolver: useTaskUpsertFormResolver(), defaultValues: toTaskUpsertDefaults(source) });
  return (
    <div className="max-w-md">
      <FormCard form={form}>
        <FormCardContent>
          <TaskUpsertFormFields />
        </FormCardContent>
      </FormCard>
    </div>
  );
}

/** The form "Neue Aufgabe" on the statics step of a PV project. */
export const New: StoryObj = {
  name: "Neue Aufgabe",
  render: () => <UpsertFormCard source={newCheckStaticsTemplate} />,
};

/** The form "Aufgabe bearbeiten" of the task "Statik prüfen". */
export const Edit: StoryObj = {
  name: "Aufgabe bearbeiten",
  render: () => <UpsertFormCard source={checkStaticsTask} />,
};
