import type { TaskStatus } from "@neckar-hub/typescript-utils/openapi-types";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { TaskStatusBadge } from "./TaskStatusBadge";

const meta = {
  title: "Task / TaskStatusBadge",
  component: TaskStatusBadge,
} satisfies Meta;

export default meta;

const statuses: TaskStatus[] = ["Open", "Assigned", "InProgress", "Completed"];

export const AllStatuses: StoryObj = {
  name: "All statuses",
  render: () => (
    <div className="flex flex-col gap-4">
      {(["with-text", "icon"] as const).map((variant) => (
        <div key={variant} className="flex items-center gap-4">
          {statuses.map((status) => (
            <TaskStatusBadge key={status} status={status} variant={variant} />
          ))}
        </div>
      ))}
    </div>
  ),
};
