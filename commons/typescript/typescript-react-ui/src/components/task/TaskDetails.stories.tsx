import { createQueryClient, QueryClientProvider } from "@neckar-hub/typescript-react-query";
import type { TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { MemoryRouter } from "react-router";
import { DialogRegistry } from "../overlays/entity-dialog";
import { TaskDetails } from "./TaskDetails";
import { annaPlaner, checkStaticsTask, completedCheckStaticsTask, openTask, paulProjektleiter, taskAssigneeOptions } from "./taskFixtures";
import type { TaskActionResponse } from "./useRunTaskAction";

const meta = {
  title: "Task / TaskDetails",
  component: TaskDetails,
} satisfies Meta;

export default meta;

const queryClient = createQueryClient();

/** Plays the server: each action answers `good` and moves the task to its next status. */
function TaskDetailsWithServer({ initialTask }: { initialTask: TaskView }): React.ReactElement {
  const [task, setTask] = useState(initialTask);

  const answer = (next: Partial<TaskView>): Promise<TaskActionResponse> => {
    setTask((current) => ({ ...current, ...next, currentVersion: current.currentVersion + 1 }));
    return Promise.resolve({ type: "good" });
  };

  return (
    <MemoryRouter>
      <QueryClientProvider client={queryClient}>
        <div className="max-w-3xl">
          <TaskDetails
            task={task}
            editLink={`/tasks/${task.id}/edit`}
            assigneeOptions={taskAssigneeOptions}
            onAssign={(request) => {
              const assignee = taskAssigneeOptions.find((option) => option.userId === request.assignee);
              if (assignee === undefined) throw new Error(`Unknown assignee ${request.assignee}`);
              return answer({
                assignment: { assignee, assigned: { at: new Date().toISOString(), by: paulProjektleiter } },
                status: task.status === "Open" ? "Assigned" : task.status,
              });
            }}
            onStart={() => answer({ status: "InProgress", started: { at: new Date().toISOString(), by: annaPlaner } })}
            onComplete={() => answer({ status: "Completed", completed: { at: new Date().toISOString(), by: annaPlaner } })}
          />
        </div>
        <DialogRegistry />
      </QueryClientProvider>
    </MemoryRouter>
  );
}

/** "Statik prüfen", assigned to Anna Planer: "Starten" shows "In Arbeit", "Beenden" then "Erledigt". */
export const CheckStatics: StoryObj = {
  name: "Statik prüfen",
  render: () => <TaskDetailsWithServer initialTask={checkStaticsTask} />,
};

export const Open: StoryObj = {
  name: "Open, without description, references and due date",
  render: () => <TaskDetailsWithServer initialTask={openTask} />,
};

export const Completed: StoryObj = {
  name: "Completed",
  render: () => <TaskDetailsWithServer initialTask={completedCheckStaticsTask} />,
};
