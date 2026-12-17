import type {
  AssignTaskRequest,
  CompleteTaskRequest,
  StartTaskRequest,
  TaskUserView,
  TaskView,
} from "@neckar-hub/typescript-utils/openapi-types";
import { cn } from "cn";
import { CalendarIcon, CheckIcon, PencilIcon, PlayIcon, UserRoundIcon } from "lucide-react";
import { useId, useState } from "react";
import { Link } from "react-router";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { ActionButton } from "../actions/ActionButton";
import { useActionLock } from "../actions/ActionLockProvider";
import { ButtonBar } from "../layout/button-bar";
import { MetaRow } from "../layout/meta-row";
import { PageSection, PageSectionHeader, PageSectionHeading } from "../layout/page";
import { Button } from "../primitives/button";
import { UnstyledButton } from "../primitives/unstyled-button";
import { formatTaskReference } from "./formatTaskReference";
import { TaskActionLog } from "./TaskActionLog";
import { taskActionsEnabledIn } from "./taskActionsEnabledIn";
import { TaskAssignDialog } from "./TaskAssignDialog";
import { TaskAssignee } from "./TaskAssignee";
import { TaskDescription } from "./TaskDescription";
import { TaskDueDate } from "./TaskDueDate";
import { TaskReferenceLine } from "./TaskReferenceLine";
import { TaskStatusBadge } from "./TaskStatusBadge";
import { TaskTitle } from "./TaskTitle";
import { type TaskActionResponse, useRunTaskAction } from "./useRunTaskAction";

interface TaskDetailsProps {
  task: TaskView;
  className?: string;
  "data-slot"?: string;
  /** The route of the form "Aufgabe bearbeiten". */
  editLink: string;
  assigneeOptions: TaskUserView[];
  onAssign: (request: AssignTaskRequest) => Promise<TaskActionResponse>;
  onStart: (request: StartTaskRequest) => Promise<TaskActionResponse>;
  onComplete: (request: CompleteTaskRequest) => Promise<TaskActionResponse>;
}

/**
 * A task with title, "Bearbeiten" while it is open, the next step, status, assignee as "Zuweisen", due date, description, references and log.
 * Each callback resolves once the page shows the changed task; a version conflict asks through the app's `<DialogRegistry />`.
 */
export function TaskDetails({
  task,
  editLink,
  assigneeOptions,
  onAssign,
  onStart,
  onComplete,
  className,
  "data-slot": dataSlot = "task-details",
}: TaskDetailsProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const runTaskAction = useRunTaskAction();
  // The version of the task when the assign dialog opened; a refetch while it is open must not move the choice onto a newer one.
  const [assignBaseVersion, setAssignBaseVersion] = useState<number | null>(null);
  const assigneeId = useId();
  const referencesId = useId();
  // One request at a time: a second one on the same version would only meet the conflict the first one causes.
  const [stepPending, setStepPending] = useState(false);
  // The assignee is no `ActionButton`, so it obeys an `ActionLockProvider` lock itself.
  const actionLock = useActionLock();
  const enabled = taskActionsEnabledIn(task.status);
  // The page offers the one next step; a completion without start stays possible through the REST route alone.
  const nextStep = enabled.start
    ? {
        icon: <PlayIcon />,
        label: t("task.actions.start"),
        done: t("task.actions.started"),
        send: () => onStart({ baseVersion: task.currentVersion }),
      }
    : enabled.complete
      ? {
          icon: <CheckIcon />,
          label: t("task.actions.complete"),
          done: t("task.actions.completed"),
          send: () => onComplete({ baseVersion: task.currentVersion }),
        }
      : undefined;

  const runStep = async (step: NonNullable<typeof nextStep>): Promise<void> => {
    setStepPending(true);
    try {
      await runTaskAction(step);
    } finally {
      setStepPending(false);
    }
  };

  const assign = (assignee: string, baseVersion: number): Promise<boolean> =>
    runTaskAction({
      label: t("task.actions.assign"),
      done: t("task.actions.assigned"),
      send: () => onAssign({ assignee, baseVersion }),
    });

  return (
    <PageSection data-slot={dataSlot} className={cn("gap-6", className)}>
      <div className="flex flex-col gap-3">
        <PageSectionHeader>
          <PageSectionHeading level="primary">
            <TaskTitle task={task} />
          </PageSectionHeading>
          <ButtonBar alignment="left" className="flex-wrap">
            {enabled.edit ? (
              <Button variant="outline" asChild>
                <Link to={editLink}>
                  <PencilIcon />
                  {t("task.actions.edit")}
                </Link>
              </Button>
            ) : null}
            {nextStep === undefined ? null : (
              // The step that follows replaces this button under the pointer, so the second click of a double click is no new step.
              <span
                className="contents"
                onClickCapture={(event) => {
                  if (event.detail > 1) event.stopPropagation();
                }}
              >
                <ActionButton
                  action={{
                    icon: nextStep.icon,
                    // `ActionButton` renders the label alone, so the icon goes into the label.
                    label: (
                      <>
                        {nextStep.icon}
                        {nextStep.label}
                      </>
                    ),
                    loading: stepPending,
                    onTrigger: () => void runStep(nextStep),
                  }}
                />
              </span>
            )}
          </ButtonBar>
        </PageSectionHeader>
        <MetaRow className="text-sm">
          <TaskStatusBadge status={task.status} variant="with-text" />
          <TaskMetaValue icon={<UserRoundIcon />} label={t("task.fields.assignee")}>
            {enabled.assign ? (
              <UnstyledButton
                className="decoration-muted-foreground underline decoration-dotted underline-offset-4 hover:decoration-solid"
                aria-label={t("task.actions.assign")}
                aria-describedby={assigneeId}
                disabled={stepPending || actionLock !== undefined}
                onClick={() => setAssignBaseVersion(task.currentVersion)}
              >
                <span id={assigneeId}>
                  <TaskAssignee task={task} />
                </span>
              </UnstyledButton>
            ) : (
              <TaskAssignee task={task} />
            )}
          </TaskMetaValue>
          {task.dueDate === null ? null : (
            <TaskMetaValue icon={<CalendarIcon />} label={t("task.fields.dueDate")}>
              {/* The screen reader reads the label of `TaskMetaValue` in place of this prefix. */}
              <span aria-hidden="true">{t("task.fields.dueOn")}</span> <TaskDueDate task={task} />
            </TaskMetaValue>
          )}
        </MetaRow>
      </div>
      {task.description === null ? null : (
        <p>
          <TaskDescription task={task} />
        </p>
      )}
      {task.references.length === 0 ? null : (
        <div className="flex flex-col gap-1">
          <span id={referencesId} className="text-muted-foreground text-sm">
            {t("task.fields.references")}
          </span>
          <ul aria-labelledby={referencesId} className="flex flex-col gap-1">
            {task.references.map((reference, index) => (
              // A task may name one reference twice, so the line alone is no unique key.
              <li key={`${index}:${formatTaskReference(reference)}`}>
                <TaskReferenceLine taskReference={reference} />
              </li>
            ))}
          </ul>
        </div>
      )}
      <div className="flex flex-col gap-3">
        <PageSectionHeading level="secondary">{t("task.log.title")}</PageSectionHeading>
        <TaskActionLog task={task} />
      </div>
      {/* Mounted per opening, so the form preselects the assignee the task has now. */}
      {assignBaseVersion === null ? null : (
        <TaskAssignDialog
          onOpenChange={(open) => {
            if (!open) setAssignBaseVersion(null);
          }}
          assigneeOptions={assigneeOptions}
          currentAssignee={task.assignment?.assignee.userId ?? null}
          onAssign={(assignee) => assign(assignee, assignBaseVersion)}
        />
      )}
    </PageSection>
  );
}

/** One value of the meta row with its icon; the label names the value for screen readers and as tooltip. */
function TaskMetaValue({ icon, label, children }: { icon: React.ReactNode; label: string; children: React.ReactNode }): React.ReactElement {
  return (
    <span className="inline-flex items-center gap-1.5" title={label}>
      <span aria-hidden="true" className="text-muted-foreground [&_svg]:size-4">
        {icon}
      </span>
      <span className="sr-only">{label}:</span>
      {children}
    </span>
  );
}
