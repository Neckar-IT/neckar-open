import { renderHook } from "@test/test-utils";
import { act } from "react";
import { type FieldErrors, useForm } from "react-hook-form";
import { describe, expect, it } from "vitest";
import type { ValidationErrorText } from "../../draft-confirmed/validation";
import { setServerValidationErrors } from "./setServerValidationErrors";

type Values = { name: string; email: string };
type Field = "name" | "email" | "address";

const formFields = { name: "name", email: "email" } as const;

function setErrors(texts: ValidationErrorText<Field>[]): FieldErrors<Values> {
  const { result } = renderHook(() => {
    const form = useForm<Values>({ defaultValues: { name: "", email: "" } });
    // Reading errors during render subscribes the hook to them, so the next render shows what setError wrote.
    return { form, errors: form.formState.errors };
  });
  act(() => {
    setServerValidationErrors(result.current.form, texts, formFields);
  });
  return result.current.errors;
}

describe("setServerValidationErrors", () => {
  it("marks a field the form owns with its text", () => {
    const errors = setErrors([{ field: "name", message: "Name fehlt" }]);

    expect(errors.name).toMatchObject({ type: "server", message: "Name fehlt" });
    expect(errors.root).toBeUndefined();
  });

  it("marks a field with its first text and puts a later text of that field at the root", () => {
    const errors = setErrors([
      { field: "name", message: "Name fehlt" },
      { field: "name", message: "Name zu kurz" },
    ]);

    expect(errors.name?.message).toBe("Name fehlt");
    expect(errors.root?.message).toBe("Name zu kurz");
  });

  it("joins every text without a field of the form at the root, one per line", () => {
    const errors = setErrors([
      { field: null, message: "Gültigkeit unter einem Tag" },
      { field: "email", message: "E-Mail fehlt" },
      { field: "address", message: "Adresse ist nicht bestätigt" },
    ]);

    expect(errors.root?.message).toBe("Gültigkeit unter einem Tag\nAdresse ist nicht bestätigt");
    expect(errors.email?.message).toBe("E-Mail fehlt");
  });
});
