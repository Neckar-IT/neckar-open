import { zodResolver } from "@hookform/resolvers/zod";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { useForm } from "react-hook-form";
import z from "zod";
import { CodeBlock } from "../../data-display/code-block";
import { Form, FormSubmitButton } from "../../forms/form";
import { SelectVatTreatment, SelectVatTreatmentFormField, VatTreatmentOutput, type VatTreatmentValue } from "./vatTreatment";

const meta = {
  title: "Quantities / vatTreatment",
} satisfies Meta;

export default meta;

export const VatTreatmentStory: StoryObj<typeof meta> = {
  name: "VAT Treatment",
  render: () => {
    const [value, setValue] = useState<VatTreatmentValue | null>({ type: "S", rate: 0.19 });

    const formSchema = z.object({
      vatTreatment: z.discriminatedUnion("type", [
        z.object({ type: z.enum(["S", "L", "M"]), rate: z.number() }),
        z.object({ type: z.enum(["Z", "E", "AE", "K", "G", "O"]) }),
      ]),
    });

    const form = useForm({
      resolver: zodResolver(formSchema),
      defaultValues: {
        vatTreatment: { type: "S", rate: 0.19 },
      },
    });

    const handleSubmit = form.handleSubmit((values) => {
      window.alert(JSON.stringify(values, null, 2));
    });

    return (
      <div className="mx-auto flex w-80 flex-col gap-12">
        <div>
          <pre className="font-bold">VAT Treatment Output</pre>
          <VatTreatmentOutput value={{ type: "S", rate: 0.19 }} />
          <VatTreatmentOutput value={{ type: "Z" }} />
          <VatTreatmentOutput value={{ type: "E" }} />
          <VatTreatmentOutput value={{ type: "AE" }} />
        </div>

        <div>
          <pre className="font-bold">Select VAT Treatment</pre>
          <SelectVatTreatment value={value} onChange={setValue} />
          <CodeBlock className="mt-1">{`value: ${JSON.stringify(value, null, 2)}`}</CodeBlock>
        </div>

        <div>
          <pre className="font-bold">Select VAT Treatment Form Field</pre>
          <Form {...form} onSubmit={handleSubmit}>
            <SelectVatTreatmentFormField formSchema={formSchema} fieldName="vatTreatment" label="Umsatzsteuerbehandlung" />
            <FormSubmitButton className="mt-1" />
          </Form>
        </div>
      </div>
    );
  },
};
