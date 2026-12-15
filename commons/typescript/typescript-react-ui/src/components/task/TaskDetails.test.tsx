import { I18nProvider } from "@neckar-hub/typescript-react-i18n";
import { NowProvider } from "@neckar-hub/typescript-react-utils/providers";
import type {
  AssignTaskRequest,
  CompleteTaskRequest,
  StartTaskRequest,
  TaskStatus,
  TaskUserView,
  TaskView,
} from "@neckar-hub/typescript-utils/openapi-types";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createStore, Provider } from "jotai";
import { MemoryRouter } from "react-router";
import { afterAll, beforeEach, describe, expect, it, vi } from "vitest";
import de from "../../localization/de.json";
import { ActionLockProvider } from "../actions/ActionLockProvider";
import { decideVersionConflict } from "../optimistic-locking/optimisticLockingTestSupport";
import { DialogRegistry } from "../overlays/entity-dialog";
import type { TaskActionsEnabled } from "./taskActionsEnabledIn";
import { TaskDetails } from "./TaskDetails";
import {
  annaPlaner,
  checkStaticsTask,
  completedCheckStaticsTask,
  openTask,
  paulProjektleiter,
  startedCheckStaticsTask,
  taskAssigneeOptions,
} from "./taskFixtures";
import { reloadTaskAfterVersionConflict, taskActionButton } from "./taskTestSupport";
import type { TaskActionResponse } from "./useRunTaskAction";

const resetQueriesMock = vi.fn();
const toastErrorMock = vi.fn();
const toastSuccessMock = vi.fn();

vi.mock("../feedback/toast", async (importOriginal) => ({
  ...(await importOriginal<Record<string, unknown>>()),
  toast: { error: (...args: unknown[]) => toastErrorMock(...args), success: (...args: unknown[]) => toastSuccessMock(...args) },
}));

vi.mock("@neckar-hub/typescript-react-query", async (importOriginal) => ({
  ...(await importOriginal<Record<string, unknown>>()),
  resetQueriesExceptPrevented: () => resetQueriesMock(),
  useQueryClient: () => ({}),
}));

// The mocked module stays in the module cache of a worker that does not isolate test files.
afterAll(() => {
  vi.doUnmock("@neckar-hub/typescript-react-query");
  vi.doUnmock("../feedback/toast");
  vi.resetModules();
});

const onAssign = vi.fn<(request: AssignTaskRequest) => Promise<TaskActionResponse>>();
const onStart = vi.fn<(request: StartTaskRequest) => Promise<TaskActionResponse>>();
const onComplete = vi.fn<(request: CompleteTaskRequest) => Promise<TaskActionResponse>>();

/** Renders the details; the returned function renders them again with the task a refetch delivers. */
function renderDetails(task: TaskView): (refetched: TaskView) => void {
  const store = createStore();
  const ui = (shown: TaskView) => (
    <I18nProvider options={{ lng: "de" }}>
      <NowProvider>
        <Provider store={store}>
          <MemoryRouter>
            <TaskDetails
              task={shown}
              editLink={`/tasks/${shown.id}/edit`}
              assigneeOptions={taskAssigneeOptions}
              onAssign={onAssign}
              onStart={onStart}
              onComplete={onComplete}
            />
          </MemoryRouter>
          <DialogRegistry />
        </Provider>
      </NowProvider>
    </I18nProvider>
  );
  const { rerender } = render(ui(task));
  return (refetched) => rerender(ui(refetched));
}

/** Chooses `assignee` in the open assign dialog; the preselected assignee alone sends nothing. */
async function chooseAssignee(dialog: HTMLElement, assignee: TaskUserView): Promise<void> {
  const user = userEvent.setup();
  await user.click(within(dialog).getByRole("combobox"));
  await user.click(await screen.findByRole("option", { name: assignee.displayName }));
}

/** Opens the assign dialog, chooses `assignee` and submits; answers the dialog. */
async function submitAssignee(assignee: TaskUserView = paulProjektleiter): Promise<HTMLElement> {
  fireEvent.click(taskActionButton("assign"));
  const dialog = await screen.findByRole("dialog");
  await chooseAssignee(dialog, assignee);
  fireEvent.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));
  return dialog;
}

const taskInStatus: Record<TaskStatus, TaskView> = {
  Open: openTask,
  Assigned: checkStaticsTask,
  InProgress: startedCheckStaticsTask,
  Completed: completedCheckStaticsTask,
};

describe("TaskDetails", () => {
  beforeEach(() => {
    onAssign.mockReset();
    onStart.mockReset();
    onComplete.mockReset();
    resetQueriesMock.mockReset();
    toastErrorMock.mockReset();
    toastSuccessMock.mockReset();
  });

  it.each<[TaskStatus, (keyof TaskActionsEnabled)[]]>([
    ["Open", ["edit", "assign", "start"]],
    ["Assigned", ["edit", "assign", "start"]],
    ["InProgress", ["edit", "assign", "complete"]],
    ["Completed", []],
  ])("offers in status %s exactly the actions %j", (status, offeredActions) => {
    renderDetails(taskInStatus[status]);

    expect(screen.queryByRole("link", { name: de.task.actions.edit }) !== null).toBe(offeredActions.includes("edit"));

    for (const action of ["assign", "start", "complete"] as const) {
      if (offeredActions.includes(action)) {
        expect(taskActionButton(action)).toBeEnabled();
      } else {
        expect(() => taskActionButton(action)).toThrow();
      }
    }
  });

  it("opens the assign dialog from the mark of a task without assignee", async () => {
    renderDetails(openTask);

    expect(taskActionButton("assign")).toHaveAccessibleDescription(de.task.details.unassigned);
    fireEvent.click(taskActionButton("assign"));

    expect(await screen.findByRole("dialog")).toHaveTextContent(de.task.assignDialog.title);
  });

  it("shows the assignee of a completed task as text", () => {
    renderDetails(completedCheckStaticsTask);

    expect(screen.getByTitle(de.task.fields.assignee)).toHaveTextContent("Anna Planer");
    expect(screen.queryByRole("button")).toBeNull();
  });

  it("shows the icon of the next step in its button", () => {
    renderDetails(startedCheckStaticsTask);

    expect(taskActionButton("complete").querySelector("svg.lucide-check")).not.toBeNull();
  });

  it("links an open task to the form that edits it", () => {
    renderDetails(checkStaticsTask);

    expect(screen.getByRole("link", { name: de.task.actions.edit })).toHaveAttribute("href", `/tasks/${checkStaticsTask.id}/edit`);
  });

  it("shows the title as heading with status, assignee, due date, description and references", () => {
    renderDetails(checkStaticsTask);

    expect(screen.getByRole("heading", { level: 1, name: "Statik prüfen" })).toBeInTheDocument();
    expect(screen.getByText(de.task.status.Assigned)).toBeInTheDocument();
    expect(screen.getByTitle(de.task.fields.assignee)).toHaveTextContent("Anna Planer");
    expect(screen.getByTitle(de.task.fields.dueDate)).toHaveTextContent(`${de.task.fields.dueOn} 27.10.2026`);
    expect(screen.getByText("Statik des Dachs vor der Montage prüfen.")).toBeInTheDocument();
    expect(screen.getByText("PvProject/4f1c9a2e-7b3d-4e8f-a1c5-6d2e9b0f3a71/workflowSteps[Statics]")).toBeInTheDocument();
  });

  it("locks the next step and the assignee under an action lock", () => {
    render(
      <I18nProvider options={{ lng: "de" }}>
        <MemoryRouter>
          <ActionLockProvider reason="Offline">
            <TaskDetails
              task={checkStaticsTask}
              editLink="/tasks/edit"
              assigneeOptions={taskAssigneeOptions}
              onAssign={onAssign}
              onStart={onStart}
              onComplete={onComplete}
            />
          </ActionLockProvider>
        </MemoryRouter>
      </I18nProvider>,
    );

    expect(taskActionButton("start")).toBeDisabled();
    expect(taskActionButton("assign")).toBeDisabled();
  });

  it("leaves out an absent due date, description and references", () => {
    renderDetails(openTask);

    expect(screen.queryByTitle(de.task.fields.dueDate)).not.toBeInTheDocument();
    expect(screen.queryByText(de.task.fields.references)).not.toBeInTheDocument();
    expect(document.querySelector("p")).toBeNull();
  });

  it("logs every action with acting user and date, oldest first", () => {
    renderDetails(completedCheckStaticsTask);

    const log = within(screen.getByRole("heading", { name: de.task.log.title }).parentElement as HTMLElement).getAllByRole("listitem");
    expect(log.map((entry) => entry.textContent)).toEqual([
      expect.stringMatching(new RegExp(`^${de.task.log.created}Paul Projektleiter · 19\\.10\\.2026`)),
      expect.stringMatching(new RegExp(`^${de.task.log.assignedTo} Anna PlanerPaul Projektleiter · 20\\.10\\.2026`)),
      expect.stringMatching(new RegExp(`^${de.task.log.started}Anna Planer · 21\\.10\\.2026`)),
      expect.stringMatching(new RegExp(`^${de.task.log.completed}Anna Planer · 23\\.10\\.2026`)),
    ]);
  });

  it("orders the log by time, so an edit before the start comes earlier and a reassignment after the start and a completion after a reopening come later", () => {
    renderDetails({
      ...completedCheckStaticsTask,
      assignment: { assignee: paulProjektleiter, assigned: { at: "2026-10-22T08:00:00Z", by: annaPlaner } },
      reopened: { at: "2026-10-24T09:00:00Z", by: paulProjektleiter },
      completed: { at: "2026-10-25T15:00:00Z", by: annaPlaner },
      edited: { at: "2026-10-20T11:00:00Z", by: paulProjektleiter },
    });

    const log = within(screen.getByRole("heading", { name: de.task.log.title }).parentElement as HTMLElement).getAllByRole("listitem");
    expect(log.map((entry) => entry.textContent)).toEqual([
      expect.stringMatching(new RegExp(`^${de.task.log.created}`)),
      expect.stringMatching(new RegExp(`^${de.task.log.edited}Paul Projektleiter · 20\\.10\\.2026`)),
      expect.stringMatching(new RegExp(`^${de.task.log.started}`)),
      expect.stringMatching(new RegExp(`^${de.task.log.assignedTo} Paul Projektleiter`)),
      expect.stringMatching(new RegExp(`^${de.task.log.reopened}`)),
      expect.stringMatching(new RegExp(`^${de.task.log.completed}`)),
    ]);
  });

  it("starts the task on the version the page shows", async () => {
    onStart.mockResolvedValue({ type: "good" });
    renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("start"));

    await waitFor(() => expect(toastSuccessMock).toHaveBeenCalledWith(de.task.actions.started));
    expect(onStart).toHaveBeenCalledWith({ baseVersion: checkStaticsTask.currentVersion });
  });

  it("takes the second click of a double click on Starten for no completion", async () => {
    onStart.mockResolvedValue({ type: "good" });
    const rerender = renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("start"), { detail: 1 });
    await waitFor(() => expect(toastSuccessMock).toHaveBeenCalledWith(de.task.actions.started));
    rerender({ ...startedCheckStaticsTask, id: checkStaticsTask.id });
    await waitFor(() => expect(taskActionButton("complete")).toBeEnabled());
    fireEvent.click(taskActionButton("complete"), { detail: 2 });
    // A click sends its request in a microtask; this lets every one of them run first.
    await new Promise((resolve) => setTimeout(resolve, 0));

    expect(onComplete).not.toHaveBeenCalled();
  });

  it("completes the started task on the version the page shows", async () => {
    onComplete.mockResolvedValue({ type: "good" });
    renderDetails(startedCheckStaticsTask);

    fireEvent.click(taskActionButton("complete"));

    await waitFor(() => expect(toastSuccessMock).toHaveBeenCalledWith(de.task.actions.completed));
    expect(onComplete).toHaveBeenCalledWith({ baseVersion: startedCheckStaticsTask.currentVersion });
  });

  it("blocks the assignment while the start runs", async () => {
    let answerStart: (response: TaskActionResponse) => void = () => {};
    onStart.mockReturnValue(new Promise((resolve) => (answerStart = resolve)));
    renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("start"));

    await waitFor(() => expect(taskActionButton("assign")).toBeDisabled());
    expect(taskActionButton("start")).toBeDisabled();
    answerStart({ type: "good" });
    await waitFor(() => expect(taskActionButton("assign")).toBeEnabled());
  });

  it("offers only to reload the changed task after a version conflict and reloads it", async () => {
    onComplete.mockResolvedValue({ type: "bad/VersionConflict", baseVersion: 3, actualVersion: 5 });
    renderDetails(startedCheckStaticsTask);

    fireEvent.click(taskActionButton("complete"));
    const conflict = await screen.findByRole("alertdialog");

    expect(conflict).toHaveTextContent(de.task.versionConflict.title);
    expect(within(conflict).queryByRole("button", { name: de.versionConflict.saveAnyway })).toBeNull();
    await reloadTaskAfterVersionConflict();
    expect(resetQueriesMock).toHaveBeenCalledOnce();
    expect(onComplete).toHaveBeenCalledOnce();
  });

  // Vitest fails the run on an unhandled rejection, so this test also proves the failure ends in the page.
  it.each([
    ["a rejected request", () => Promise.reject(new Error("Service unreachable"))],
    [
      "a callback that throws",
      () => {
        throw new Error("Unknown task");
      },
    ],
  ])("ends %s in the page and offers the step again", async (_name, failingStart) => {
    onStart.mockImplementation(failingStart);
    renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("start"));

    await waitFor(() => expect(onStart).toHaveBeenCalledOnce());
    await waitFor(() => expect(taskActionButton("start")).toBeEnabled());
    expect(toastSuccessMock).not.toHaveBeenCalled();
  });

  it("preselects no employee for an assignee outside the options", async () => {
    renderDetails({
      ...checkStaticsTask,
      assignment: {
        ...checkStaticsTask.assignment!,
        assignee: { userId: "9a1b2c3d-4e5f-4a6b-8c7d-0e1f2a3b4c5d", displayName: "Eva Ehemalig" },
      },
    });

    fireEvent.click(taskActionButton("assign"));
    const dialog = await screen.findByRole("dialog");
    fireEvent.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));

    expect(await within(dialog).findByText("Darf nicht leer sein")).toBeInTheDocument();
    expect(onAssign).not.toHaveBeenCalled();
  });

  it("assigns on the version the task had when the dialog opened, also after a refetch meanwhile", async () => {
    onAssign.mockResolvedValue({ type: "good" });
    const rerender = renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("assign"));
    const dialog = await screen.findByRole("dialog");
    rerender({ ...checkStaticsTask, currentVersion: checkStaticsTask.currentVersion + 1 });
    await chooseAssignee(dialog, paulProjektleiter);
    fireEvent.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));

    await waitFor(() =>
      expect(onAssign).toHaveBeenCalledWith({ assignee: paulProjektleiter.userId, baseVersion: checkStaticsTask.currentVersion }),
    );
  });

  it("sends the choice of the employee another user assigned meanwhile, so the version conflict tells about the change", async () => {
    onAssign.mockResolvedValue({ type: "good" });
    const rerender = renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("assign"));
    const dialog = await screen.findByRole("dialog");
    rerender({
      ...checkStaticsTask,
      assignment: { assignee: paulProjektleiter, assigned: { at: "2026-10-21T08:00:00Z", by: annaPlaner } },
      currentVersion: checkStaticsTask.currentVersion + 1,
    });
    await chooseAssignee(dialog, paulProjektleiter);
    fireEvent.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));

    await waitFor(() =>
      expect(onAssign).toHaveBeenCalledWith({ assignee: paulProjektleiter.userId, baseVersion: checkStaticsTask.currentVersion }),
    );
  });

  it("asks for an employee before it assigns a task without assignee", async () => {
    renderDetails(openTask);

    fireEvent.click(taskActionButton("assign"));
    const dialog = await screen.findByRole("dialog");
    fireEvent.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));

    expect(await within(dialog).findByText("Darf nicht leer sein")).toBeInTheDocument();
    expect(onAssign).not.toHaveBeenCalled();
  });

  it.each([
    ["a rejected request", () => Promise.reject(new Error("Service unreachable"))],
    [
      "a callback that throws",
      () => {
        throw new Error("Unknown task");
      },
    ],
  ])("keeps the assign dialog open after %s", async (_name, failingAssign) => {
    onAssign.mockImplementation(failingAssign);
    renderDetails(checkStaticsTask);

    const dialog = await submitAssignee();

    await waitFor(() => expect(onAssign).toHaveBeenCalledOnce());
    await waitFor(() => expect(within(dialog).getByRole("button", { name: de.task.actions.assign })).toBeEnabled());
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(toastSuccessMock).not.toHaveBeenCalled();
  });

  it("closes the assign dialog and reports a task that no longer exists", async () => {
    onAssign.mockResolvedValue({ type: "bad/NotFound" });
    renderDetails(checkStaticsTask);

    await submitAssignee();
    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());

    expect(toastErrorMock).toHaveBeenCalledWith(de.task.actions.notFound);
    expect(resetQueriesMock).toHaveBeenCalledOnce();
  });

  it("closes the assign dialog after a version conflict answered with reload", async () => {
    onAssign.mockResolvedValue({ type: "bad/VersionConflict", baseVersion: 2, actualVersion: 3 });
    renderDetails(checkStaticsTask);

    await submitAssignee();
    await reloadTaskAfterVersionConflict();

    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
    expect(resetQueriesMock).toHaveBeenCalledOnce();
  });

  it("assigns the task to the employee chosen in the dialog", async () => {
    onAssign.mockResolvedValue({ type: "good" });
    const user = userEvent.setup();
    renderDetails(openTask);

    await user.click(taskActionButton("assign"));
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("combobox"));
    await user.click(await screen.findByRole("option", { name: paulProjektleiter.displayName }));
    await user.click(within(dialog).getByRole("button", { name: de.task.actions.assign }));

    await waitFor(() =>
      expect(onAssign).toHaveBeenCalledWith({ assignee: paulProjektleiter.userId, baseVersion: openTask.currentVersion }),
    );
  });

  it("closes the assign dialog without a request when the preselected assignee stays", async () => {
    renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("assign"));
    fireEvent.click(within(await screen.findByRole("dialog")).getByRole("button", { name: de.task.actions.assign }));

    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
    expect(onAssign).not.toHaveBeenCalled();
  });

  it("assigns another employee and toasts the assignment", async () => {
    onAssign.mockResolvedValue({ type: "good" });
    renderDetails(checkStaticsTask);

    await submitAssignee(paulProjektleiter);

    await waitFor(() => expect(toastSuccessMock).toHaveBeenCalledWith(de.task.actions.assigned));
    expect(onAssign).toHaveBeenCalledWith({ assignee: paulProjektleiter.userId, baseVersion: checkStaticsTask.currentVersion });
  });

  it("preselects the assignee of the refetched task when the dialog opens again", async () => {
    const rerender = renderDetails(checkStaticsTask);
    fireEvent.click(taskActionButton("assign"));
    expect(within(await screen.findByRole("dialog")).getByRole("combobox")).toHaveTextContent(annaPlaner.displayName);
    fireEvent.click(within(screen.getByRole("dialog")).getByRole("button", { name: de.task.actions.assign }));
    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());

    rerender({
      ...checkStaticsTask,
      assignment: { assignee: paulProjektleiter, assigned: { at: "2026-10-21T08:00:00Z", by: paulProjektleiter } },
      currentVersion: 3,
    });
    fireEvent.click(taskActionButton("assign"));

    expect(within(await screen.findByRole("dialog")).getByRole("combobox")).toHaveTextContent(paulProjektleiter.displayName);
  });

  it("leaves the task as it is after a version conflict answered with cancel", async () => {
    onStart.mockResolvedValue({ type: "bad/VersionConflict", baseVersion: 2, actualVersion: 3 });
    renderDetails(checkStaticsTask);

    fireEvent.click(taskActionButton("start"));
    await decideVersionConflict("Cancel");

    expect(onStart).toHaveBeenCalledOnce();
    expect(resetQueriesMock).not.toHaveBeenCalled();
    await waitFor(() => expect(taskActionButton("start")).toBeEnabled());
    expect(taskActionButton("assign")).toBeEnabled();
  });

  it("keeps the assign dialog open after a version conflict answered with cancel", async () => {
    onAssign.mockResolvedValue({ type: "bad/VersionConflict", baseVersion: 2, actualVersion: 3 });
    renderDetails(checkStaticsTask);

    await submitAssignee();
    // The assign dialog has a cancel button of its own; the conflict dialog has to be open before its answer is clicked.
    await screen.findByRole("alertdialog");
    await decideVersionConflict("Cancel");

    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(onAssign).toHaveBeenCalledOnce();
  });

  it("reports a task that no longer exists", async () => {
    onComplete.mockResolvedValue({ type: "bad/NotFound" });
    renderDetails(startedCheckStaticsTask);

    fireEvent.click(taskActionButton("complete"));

    await waitFor(() => expect(toastErrorMock).toHaveBeenCalledWith(de.task.actions.notFound));
    expect(onComplete).toHaveBeenCalledOnce();
    expect(resetQueriesMock).toHaveBeenCalledOnce();
  });
});
