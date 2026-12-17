import type { TaskUpsertSource } from "@neckar-hub/typescript-utils/openapi-types";
import { fireEvent, render, screen, waitFor } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { useForm } from "react-hook-form";
import { describe, expect, it, vi } from "vitest";
import { Form } from "../forms/form";
import { checkStaticsTask, newCheckStaticsTemplate } from "./taskFixtures";
import { TaskUpsertFormFields } from "./TaskUpsertFormFields";
import { type TaskUpsertRequestSchema, toTaskUpsertDefaults } from "./taskUpsertRequestSchema";
import { useTaskUpsertFormResolver } from "./useTaskUpsertFormResolver";

function UpsertForm({
  source,
  onSubmit,
}: {
  source: TaskUpsertSource;
  onSubmit: (values: TaskUpsertRequestSchema) => void;
}): React.ReactElement {
  const form = useForm({ resolver: useTaskUpsertFormResolver(), defaultValues: toTaskUpsertDefaults(source) });
  return (
    <Form {...form} onSubmit={form.handleSubmit(onSubmit)}>
      <TaskUpsertFormFields />
      <button type="submit">Save</button>
    </Form>
  );
}

async function submitWithTitle(title: string): Promise<void> {
  const titleInput = screen.getByRole("textbox", { name: /Title/ });
  await userEvent.clear(titleInput);
  // One input event for the whole title: typing 200 characters renders the form 200 times and exceeds the test timeout under load.
  await userEvent.paste(title);
  fireEvent.click(screen.getByRole("button", { name: "Save" }));
}

describe("TaskUpsertFormFields", () => {
  it("submits a new task with the id and the references of its template", async () => {
    const onSubmit = vi.fn();
    render(<UpsertForm source={newCheckStaticsTemplate} onSubmit={onSubmit} />);

    await submitWithTitle("Statik prüfen");

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toEqual({
      id: newCheckStaticsTemplate.id,
      title: "Statik prüfen",
      description: null,
      dueDate: null,
      references: newCheckStaticsTemplate.references,
    });
  });

  it("submits the changed title of a stored task with its description and due date", async () => {
    const onSubmit = vi.fn();
    render(<UpsertForm source={checkStaticsTask} onSubmit={onSubmit} />);

    await submitWithTitle("Statik des Dachs prüfen");

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toMatchObject({
      id: checkStaticsTask.id,
      title: "Statik des Dachs prüfen",
      description: "Statik des Dachs vor der Montage prüfen.",
      dueDate: "2026-10-27",
    });
  });

  it("submits a title of 200 characters with surrounding spaces untrimmed", async () => {
    const onSubmit = vi.fn();
    const title = ` ${"a".repeat(200)} `;
    render(<UpsertForm source={checkStaticsTask} onSubmit={onSubmit} />);

    await submitWithTitle(title);

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toMatchObject({ title });
  });

  it("refuses a blank title", async () => {
    const onSubmit = vi.fn();
    render(<UpsertForm source={checkStaticsTask} onSubmit={onSubmit} />);

    await submitWithTitle("   ");

    await waitFor(() => expect(screen.getByRole("textbox", { name: /Title/ })).toHaveAttribute("aria-invalid", "true"));
    expect(onSubmit).not.toHaveBeenCalled();
  });
});
