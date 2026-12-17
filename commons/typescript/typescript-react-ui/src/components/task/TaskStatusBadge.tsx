import type { TaskStatus } from "@neckar-hub/typescript-utils/openapi-types";
import { CircleCheckIcon, CircleIcon, CirclePlayIcon, CircleUserIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";
import { StatusBadge, type StatusBadgeTone, type StatusBadgeVariant } from "../entities/status-badge/StatusBadge";

interface TaskStatusBadgeProps {
  status: TaskStatus;
  variant?: StatusBadgeVariant;
  className?: string;
  "data-slot"?: string;
}

/** Badge showing the status of a task as a toned Lucide icon; the `with-text` variant adds its text, such as "Zugewiesen". */
export function TaskStatusBadge({
  status,
  variant,
  className,
  "data-slot": dataSlot = "task-status-badge",
}: TaskStatusBadgeProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const { tone, icon } = taskStatusLook(status);
  return (
    <StatusBadge data-slot={dataSlot} tone={tone} icon={icon} label={t(`task.status.${status}`)} variant={variant} className={className} />
  );
}

function taskStatusLook(status: TaskStatus): { tone: StatusBadgeTone; icon: React.ReactNode } {
  switch (status) {
    case "Open":
      return { tone: "muted", icon: <CircleIcon /> };
    case "Assigned":
      return { tone: "muted", icon: <CircleUserIcon /> };
    case "InProgress":
      return { tone: "info", icon: <CirclePlayIcon /> };
    case "Completed":
      return { tone: "success", icon: <CircleCheckIcon /> };
    default:
      throw new Error(`Unexpected value in Switch Statement: status`);
  }
}
