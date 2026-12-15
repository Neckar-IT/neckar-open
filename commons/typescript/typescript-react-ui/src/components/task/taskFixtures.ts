import type { NewTaskTemplate, TaskUserView, TaskTableEntry, TaskView } from "@neckar-hub/typescript-utils/openapi-types";

export const annaPlaner: TaskUserView = { userId: "1d7f3b9e-6a2c-4e8b-b4d0-3c5e7a9f1b62", displayName: "Anna Planer" };

export const paulProjektleiter: TaskUserView = { userId: "2e8a4c0f-7b3d-4f9c-a5e1-4d6f8b0a2c73", displayName: "Paul Projektleiter" };

export const taskAssigneeOptions: TaskUserView[] = [annaPlaner, paulProjektleiter];

/** The task "Statik prüfen" on the statics step of a PV project, assigned to Anna Planer and not started. */
export const checkStaticsTask: TaskView = {
  id: "3f9b5d1a-8c4e-4a0d-b6f2-5e7a9c1b3d84",
  title: "Statik prüfen",
  description: "Statik des Dachs vor der Montage prüfen.",
  references: [
    {
      root: { entityType: "PvProject", entityId: "4f1c9a2e-7b3d-4e8f-a1c5-6d2e9b0f3a71" },
      path: [{ property: "workflowSteps", key: "Statics" }],
    },
  ],
  status: "Assigned",
  created: { at: "2026-10-19T08:30:00Z", by: paulProjektleiter },
  dueDate: "2026-10-27",
  assignment: { assignee: annaPlaner, assigned: { at: "2026-10-20T09:15:00Z", by: paulProjektleiter } },
  started: null,
  completed: null,
  reopened: null,
  edited: null,
  currentVersion: 2,
};

/** The empty form of a new task on the statics step of the PV project of "Statik prüfen". */
export const newCheckStaticsTemplate: NewTaskTemplate = {
  id: "6a2e8c4f-1b9d-4f3a-8c7e-2d5b9a0f4e16",
  title: null,
  description: null,
  dueDate: null,
  references: checkStaticsTask.references,
};

/** "Statik prüfen" of a second PV project, started. */
export const startedCheckStaticsTask: TaskView = {
  ...checkStaticsTask,
  id: "c3e5a7b9-1d2f-4a6c-8e0b-2f4d6a8c0e13",
  references: [
    {
      root: { entityType: "PvProject", entityId: "6a2d8f4b-3c1e-4d7a-9b5f-0e8c2a4d6f19" },
      path: [{ property: "workflowSteps", key: "Statics" }],
    },
  ],
  status: "InProgress",
  started: { at: "2026-10-21T07:45:00Z", by: annaPlaner },
  currentVersion: 3,
};

/** "Statik prüfen" of a third PV project, completed. */
export const completedCheckStaticsTask: TaskView = {
  ...startedCheckStaticsTask,
  id: "e7a1c3d5-9b2f-4e6a-a0c8-4d6f8b0a2c35",
  references: [
    {
      root: { entityType: "PvProject", entityId: "9e4b0c6d-5f2a-4b8e-a3d1-7c9f1e3b5a27" },
      path: [{ property: "workflowSteps", key: "Statics" }],
    },
  ],
  status: "Completed",
  completed: { at: "2026-10-23T15:10:00Z", by: annaPlaner },
  currentVersion: 4,
};

/** A task nobody took yet, without description, references and due date. */
export const openTask: TaskView = {
  id: "2a7d9e1b-4c3f-4b8a-9e6d-0f5c1b2a3d4e",
  title: "Netzanmeldung vorbereiten",
  description: null,
  references: [],
  status: "Open",
  created: { at: "2026-10-22T10:00:00Z", by: paulProjektleiter },
  dueDate: null,
  assignment: null,
  started: null,
  completed: null,
  reopened: null,
  edited: null,
  currentVersion: 1,
};

export function toTaskTableEntry(task: TaskView): TaskTableEntry {
  return {
    id: task.id,
    title: task.title,
    status: task.status,
    created: task.created,
    assignee: task.assignment?.assignee ?? null,
    dueDate: task.dueDate,
  };
}

export const taskTableEntries: TaskTableEntry[] = [checkStaticsTask, openTask, startedCheckStaticsTask, completedCheckStaticsTask].map(
  toTaskTableEntry,
);
