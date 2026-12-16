import { zodResolver } from "@hookform/resolvers/zod";
import { fireEvent, render, screen, waitFor } from "@test/test-utils";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { describe, expect, it } from "vitest";
import { z } from "zod";
import { ButtonBar } from "../../layout/button-bar";
import { Button } from "../../primitives/button";
import { TextInputFormField } from "../text-input-form-field";
import { FormCard, FormCardContent, FormCardFooter } from "./FormCard";

const rootMessage = "Die drei Arbeitsschritte ergeben zusammen nicht 100 %.";

const formSchema = z.object({
  name: z.string().nonempty("Name must not be empty"),
});

type FormSchema = z.infer<typeof formSchema>;

function Harness({ name, rootError, message = rootMessage }: { name: string; rootError: boolean; message?: string }): React.ReactElement {
  const form = useForm<FormSchema>({
    resolver: zodResolver(formSchema),
    defaultValues: { name },
  });

  useEffect(() => {
    if (rootError) {
      form.setError("root", { type: "server", message });
    }
  }, [form, rootError, message]);

  return (
    <FormCard form={form} onSubmit={form.handleSubmit(() => {})}>
      <FormCardContent>
        <TextInputFormField formSchema={formSchema} fieldName="name" label="Name" />
      </FormCardContent>
      <FormCardFooter>
        <ButtonBar>
          <Button type="submit">Submit</Button>
        </ButtonBar>
      </FormCardFooter>
    </FormCard>
  );
}

describe("FormRootErrorMessage", () => {
  it("renders the root error above the submit button of a FormCard", async () => {
    render(<Harness name="Montage" rootError={true} />);

    const alert = await screen.findByRole("alert");
    expect(alert.textContent).toBe(rootMessage);
    const submit = screen.getByRole("button", { name: "Submit" });
    expect(alert.compareDocumentPosition(submit) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it("keeps each line of a multi-line root error on its own line", async () => {
    render(<Harness name="Montage" rootError={true} message={"Erste Regel\nZweite Regel"} />);

    const alert = await screen.findByRole("alert");
    expect(alert.textContent).toBe("Erste Regel\nZweite Regel");
    expect(alert.className).toContain("whitespace-pre-line");
  });

  it("renders no alert for a field error without a root error", async () => {
    render(<Harness name="" rootError={false} />);

    fireEvent.click(screen.getByRole("button", { name: "Submit" }));

    await waitFor(() => expect(screen.getByText("Name must not be empty")).toBeTruthy());
    expect(screen.queryByRole("alert")).toBeNull();
  });
});
