import type { Meta, StoryObj } from "@storybook/react-vite";
import { useForm } from "react-hook-form";
import { FormCard, FormCardContent } from "../forms/form";
import { TaskCreateFormFields } from "./TaskCreateFormFields";
import { taskCreateDefaultValues } from "./taskCreateRequestSchema";
import { checkStaticsTask, taskAssigneeOptions } from "./taskFixtures";
import { useTaskCreateFormResolver } from "./useTaskCreateFormResolver";

const meta = {
  title: "Task / TaskCreateFormFields",
  component: TaskCreateFormFields,
} satisfies Meta;

export default meta;

/** The form "Neue Aufgabe" filled with "Statik prüfen". */
export const CheckStatics: StoryObj = {
  name: "Statik prüfen",
  render: () => {
    const form = useForm({
      mode: "onTouched",
      resolver: useTaskCreateFormResolver(),
      defaultValues: {
        ...taskCreateDefaultValues,
        title: checkStaticsTask.title,
        description: checkStaticsTask.description,
        dueDate: checkStaticsTask.dueDate,
        assignee: checkStaticsTask.assignment?.assignee.userId ?? null,
      },
    });
    return (
      <div className="max-w-md">
        <FormCard form={form}>
          <FormCardContent>
            <TaskCreateFormFields assigneeOptions={taskAssigneeOptions} />
          </FormCardContent>
        </FormCard>
      </div>
    );
  },
};
