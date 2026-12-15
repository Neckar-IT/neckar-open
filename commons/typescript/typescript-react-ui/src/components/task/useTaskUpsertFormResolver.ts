import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import type { Resolver } from "react-hook-form";
import type { z } from "zod";
import { taskUpsertRequestSchema, type TaskUpsertRequestSchema } from "./taskUpsertRequestSchema";

/** The resolver of the form of a task over `taskUpsertRequestSchema`. */
export function useTaskUpsertFormResolver(): Resolver<z.input<typeof taskUpsertRequestSchema>, unknown, TaskUpsertRequestSchema> {
  return useMemo(() => zodResolver(taskUpsertRequestSchema), []);
}
