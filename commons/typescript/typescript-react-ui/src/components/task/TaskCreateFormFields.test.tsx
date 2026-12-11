import { fireEvent, render, screen, waitFor } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { useForm } from "react-hook-form";
import { describe, expect, it, vi } from "vitest";
import { Form } from "../forms/form";
import { TaskCreateFormFields } from "./TaskCreateFormFields";
import { type TaskCreateRequestSchema, taskCreateDefaultValues } from "./taskCreateRequestSchema";
import { paulProjektleiter, taskAssigneeOptions } from "./taskFixtures";
import { useTaskCreateFormResolver } from "./useTaskCreateFormResolver";

function CreateForm({ onSubmit }: { onSubmit: (values: TaskCreateRequestSchema) => void }): React.ReactElement {
  const form = useForm({ resolver: useTaskCreateFormResolver(), defaultValues: taskCreateDefaultValues });
  return (
    <Form {...form} onSubmit={form.handleSubmit(onSubmit)}>
      <TaskCreateFormFields assigneeOptions={taskAssigneeOptions} />
      <button type="submit">Create</button>
    </Form>
  );
}

async function submitWithTitle(title: string): Promise<void> {
  await userEvent.type(screen.getByRole("textbox", { name: /Title/ }), title);
  fireEvent.click(screen.getByRole("button", { name: "Create" }));
}

describe("TaskCreateFormFields", () => {
  it("submits the title without assignee and due date", async () => {
    const onSubmit = vi.fn();
    render(<CreateForm onSubmit={onSubmit} />);

    await submitWithTitle("Statik prüfen");

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toEqual({ title: "Statik prüfen", description: null, dueDate: null, assignee: null });
  });

  it("submits the employee chosen as assignee", async () => {
    const onSubmit = vi.fn();
    const user = userEvent.setup();
    render(<CreateForm onSubmit={onSubmit} />);

    await user.click(screen.getByRole("combobox"));
    await user.click(await screen.findByRole("option", { name: paulProjektleiter.displayName }));
    await submitWithTitle("Statik prüfen");

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toMatchObject({ assignee: paulProjektleiter.userId });
  });

  it("submits a title of 200 characters with surrounding spaces untrimmed", async () => {
    const onSubmit = vi.fn();
    const title = ` ${"a".repeat(200)} `;
    render(<CreateForm onSubmit={onSubmit} />);

    await submitWithTitle(title);

    await waitFor(() => expect(onSubmit).toHaveBeenCalled());
    expect(onSubmit.mock.calls[0]?.[0]).toMatchObject({ title });
  });

  it("refuses a blank title", async () => {
    const onSubmit = vi.fn();
    render(<CreateForm onSubmit={onSubmit} />);

    await submitWithTitle("   ");

    await waitFor(() => expect(screen.getByRole("textbox", { name: /Title/ })).toHaveAttribute("aria-invalid", "true"));
    expect(onSubmit).not.toHaveBeenCalled();
  });
});
