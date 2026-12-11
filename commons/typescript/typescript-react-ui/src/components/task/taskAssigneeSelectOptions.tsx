import type { TaskUserView } from "@neckar-hub/typescript-utils/openapi-types";
import { TaskUserDisplayName } from "./TaskUserDisplayName";

interface TaskAssigneeOption {
  id: string;
  user: TaskUserView;
}

/** The employees of a "Bearbeiter" select field, each with the user id as value. */
export function toTaskAssigneeOptions(users: TaskUserView[]): TaskAssigneeOption[] {
  return users.map((user) => ({ id: user.userId, user }));
}

export function renderTaskAssigneeOption(option: TaskAssigneeOption): React.ReactNode {
  return <TaskUserDisplayName taskUser={option.user} />;
}
