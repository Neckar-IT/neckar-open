import type { Meta, StoryObj } from "@storybook/react-vite";
import { MemoryRouter } from "react-router";
import { taskTableEntries } from "./taskFixtures";
import { TaskTable } from "./TaskTable";

const meta = {
  title: "Task / TaskTable",
  component: TaskTable,
  tags: ["responsive"],
} satisfies Meta;

export default meta;

/** "Statik prüfen" assigned, started and completed, next to an open task without assignee and due date. */
export const Tasks: StoryObj = {
  name: "Tasks",
  render: () => (
    <MemoryRouter>
      <TaskTable entries={taskTableEntries} taskLink={(taskId) => `/tasks/${taskId}`} />
    </MemoryRouter>
  ),
};
