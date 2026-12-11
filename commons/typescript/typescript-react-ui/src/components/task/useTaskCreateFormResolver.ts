import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import type { Resolver } from "react-hook-form";
import type { z } from "zod";
import { taskCreateRequestSchema, type TaskCreateRequestSchema } from "./taskCreateRequestSchema";

/** The resolver of the form "Neue Aufgabe" over `taskCreateRequestSchema`. */
export function useTaskCreateFormResolver(): Resolver<z.input<typeof taskCreateRequestSchema>, unknown, TaskCreateRequestSchema> {
  return useMemo(() => zodResolver(taskCreateRequestSchema), []);
}
