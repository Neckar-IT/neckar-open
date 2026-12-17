import type { TaskActionView, TaskView } from "@neckar-hub/typescript-utils/openapi-types";
import { cn } from "cn";
import { CheckIcon, CirclePlusIcon, PencilIcon, PlayIcon, RotateCcwIcon, UserRoundIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { TaskActionTime } from "./TaskActionTime";
import { TaskUserDisplayName } from "./TaskUserDisplayName";

interface TaskActionLogEntry {
  key: string;
  icon: React.ReactNode;
  label: React.ReactNode;
  action: TaskActionView;
}

/**
 * The actions on a task as a vertical timeline, oldest first: creation, the current assignment, start, completion, the latest
 * reopening and the latest edit, each with icon, acting user and time.
 */
export function TaskActionLog({
  task,
  className,
  "data-slot": dataSlot = "task-action-log",
}: {
  task: TaskView;
  className?: string;
  "data-slot"?: string;
}): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const entries: TaskActionLogEntry[] = [{ key: "created", icon: <CirclePlusIcon />, label: t("task.log.created"), action: task.created }];
  if (task.assignment !== null) {
    entries.push({
      key: "assigned",
      icon: <UserRoundIcon />,
      label: (
        <>
          {t("task.log.assignedTo")} <TaskUserDisplayName taskUser={task.assignment.assignee} />
        </>
      ),
      action: task.assignment.assigned,
    });
  }
  if (task.started !== null) {
    entries.push({ key: "started", icon: <PlayIcon />, label: t("task.log.started"), action: task.started });
  }
  if (task.completed !== null) {
    entries.push({ key: "completed", icon: <CheckIcon />, label: t("task.log.completed"), action: task.completed });
  }
  if (task.reopened !== null) {
    entries.push({ key: "reopened", icon: <RotateCcwIcon />, label: t("task.log.reopened"), action: task.reopened });
  }
  if (task.edited !== null) {
    entries.push({ key: "edited", icon: <PencilIcon />, label: t("task.log.edited"), action: task.edited });
  }
  // The push order is not the time order: an edit can precede a start, a reassignment can follow it, a second completion follows the reopening.
  const ordered = entries.toSorted((first, second) => Date.parse(first.action.at) - Date.parse(second.action.at));

  return (
    <ol data-slot={dataSlot} className={cn("flex flex-col", className)}>
      {ordered.map((entry, index) => (
        <li key={entry.key} className="relative flex gap-3 pb-5 last:pb-0">
          {index < ordered.length - 1 ? <span aria-hidden="true" className="bg-border absolute top-8 bottom-1 left-3.75 w-px" /> : null}
          <span className="bg-muted text-muted-foreground flex size-8 shrink-0 items-center justify-center rounded-full [&_svg]:size-4">
            {entry.icon}
          </span>
          <div className="flex min-w-0 flex-col pt-1">
            <span className="text-sm font-medium">{entry.label}</span>
            <span className="text-muted-foreground text-xs">
              <TaskUserDisplayName taskUser={entry.action.by} /> · <TaskActionTime taskAction={entry.action} />
            </span>
          </div>
        </li>
      ))}
    </ol>
  );
}
