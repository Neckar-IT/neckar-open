import type { TaskTableEntry } from "@neckar-hub/typescript-utils/openapi-types";
import { TranslateEmbedded } from "../../localization/TranslateEmbedded";
import type { ResponsiveColumnDefinition } from "../data-display/responsive-table";
import { TaskCreatedOn } from "./TaskCreatedOn";
import { TaskDisplay } from "./TaskDisplay";
import { TaskDueDate } from "./TaskDueDate";
import { TaskUserDisplayName } from "./TaskUserDisplayName";

/** The columns of `TaskTable`, for a product that renders its own table of tasks. */
export function taskTableColumns(): ResponsiveColumnDefinition<TaskTableEntry>[] {
  return [
    {
      id: "title",
      header: <TranslateEmbedded textKey="task.fields.title" />,
      viewOnMobile: "primary-header",
      relativeWidth: 2,
      cell: (entry) => <TaskDisplay task={entry} className="font-semibold" />,
    },
    {
      id: "createdBy",
      header: <TranslateEmbedded textKey="task.fields.createdBy" />,
      cell: (entry) => <TaskUserDisplayName taskUser={entry.created.by} />,
    },
    {
      id: "createdOn",
      header: <TranslateEmbedded textKey="task.fields.createdOn" />,
      cell: (entry) => <TaskCreatedOn task={entry} />,
    },
    {
      id: "assignee",
      header: <TranslateEmbedded textKey="task.fields.assignee" />,
      cell: (entry) => <TaskUserDisplayName taskUser={entry.assignee} />,
    },
    {
      id: "dueDate",
      header: <TranslateEmbedded textKey="task.fields.dueDate" />,
      cell: (entry) => <TaskDueDate task={entry} />,
    },
  ];
}
