import type { TaskTableEntry } from "@neckar-hub/typescript-utils/openapi-types";
import { useMemo } from "react";
import { ResponsiveTable } from "../data-display/responsive-table";
import { taskTableColumns } from "./taskTableColumns";

interface TaskTableProps {
  entries: TaskTableEntry[];
  /** The route of the details page of a task; each row links there. */
  taskLink: (taskId: string) => string;
}

/** The tasks of a product with status icon and title, creator, creation date, assignee and due date. */
export function TaskTable({ entries, taskLink }: TaskTableProps): React.ReactElement {
  const columns = useMemo(() => taskTableColumns(), []);
  return <ResponsiveTable data={entries} config={{ columns, rowLink: (entry) => taskLink(entry.id) }} />;
}
