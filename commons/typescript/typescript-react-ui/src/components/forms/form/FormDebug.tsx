import { isDevelopmentStage } from "@neckar-hub/typescript-utils/runtime-context";
import { cn } from "cn";
import { type FieldErrors, useFormContext } from "react-hook-form";
import { Popover, PopoverContent, PopoverTrigger } from "../../primitives/popover";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "../../primitives/tabs";

interface FormDebugProps {
  className?: string;
  "data-slot"?: string;
}

/**
 * Enables the React Hook Form DevTools for debugging forms.
 *
 * Gated on the deployment stage resolved at serve time, not on `import.meta.env.DEV`. The latter is
 * a build-time constant that is false in every built image, so the panel was missing on exactly the
 * deployments one debugs against — dev.<product>.neckar.it — and only ever showed up in a local
 * `pnpm dev`. The stage comes from the container environment, so one image stays servable on every
 * stage and the panel appears wherever that stage is Development.
 *
 * This costs no bundle size: [Form] renders this component unconditionally, so its code ships
 * either way — only the display was ever gated.
 */
export function FormDebug({ className, "data-slot": dataSlot = "form-debug" }: FormDebugProps): React.ReactNode {
  const ctx = useFormContext();

  if (ctx === null) {
    throw new Error("FormDebug must be used within a FormProvider or useFormContext");
  }

  if (!isDevelopmentStage()) {
    return null;
  }

  return <FormValidationStateDebug data-slot={dataSlot} className={className} />;
}

export function FormValidationStateDebug({
  className,
  "data-slot": dataSlot = "form-validation-state-debug",
}: FormDebugProps): React.ReactNode {
  const form = useFormContext();

  const errors = form.formState.errors;
  const errorList = flattenErrors(errors);

  return (
    <Popover modal={false}>
      <PopoverTrigger asChild>
        <button
          type="button"
          data-slot={dataSlot}
          className={cn("bg-muted text-foreground hover:bg-muted/80 fixed top-3 right-3 z-9999 h-10 w-10 rounded-full shadow", className)}
          aria-label="Show validation debug info"
        >
          🐞
        </button>
      </PopoverTrigger>

      <PopoverContent
        preventCloseOnClickOutside={true}
        preventCloseOnFocusOutside={true}
        side="left"
        align="end"
        className="bg-popover text-popover-foreground w-[520px] max-w-none space-y-3 rounded-md border p-3 text-sm shadow-lg"
      >
        {/* short summary */}
        {errorList.length > 0 ? (
          <ul className="divide-border divide-y">
            {errorList.map((err) => {
              const [path, message] = err.split(": ");
              return (
                <li key={err} className="flex items-baseline justify-between gap-4 py-1">
                  <span className="text-muted-foreground max-w-60 overflow-hidden font-mono text-ellipsis whitespace-nowrap" title={path}>
                    {path}
                  </span>
                  <span className="text-state-error text-right whitespace-nowrap">{message}</span>
                </li>
              );
            })}
          </ul>
        ) : (
          <div className="text-state-success text-sm">No validation errors</div>
        )}

        <div className="text-muted-foreground flex items-center justify-between text-xs">
          <span>isSubmitting: {String(form.formState.isSubmitting)}</span>
          <span>isValid: {String(form.formState.isValid)}</span>
        </div>

        <Tabs defaultValue="errors" className="flex flex-col gap-2">
          <TabsList className="border-border inline-flex gap-2 border-b pb-1">
            <TabsTrigger
              value="errors"
              className="data-[state=active]:bg-muted data-[state=active]:text-foreground rounded px-2 py-1 text-xs"
            >
              Errors
            </TabsTrigger>
            <TabsTrigger
              value="values"
              className="data-[state=active]:bg-muted data-[state=active]:text-foreground rounded px-2 py-1 text-xs"
            >
              Values
            </TabsTrigger>
            <TabsTrigger
              value="defaultValues"
              className="data-[state=active]:bg-muted data-[state=active]:text-foreground rounded px-2 py-1 text-xs"
            >
              Default Values
            </TabsTrigger>
            <TabsTrigger
              value="dirtyFields"
              className="data-[state=active]:bg-muted data-[state=active]:text-foreground rounded px-2 py-1 text-xs"
            >
              Dirty Fields
            </TabsTrigger>
            <TabsTrigger
              value="state"
              className="data-[state=active]:bg-muted data-[state=active]:text-foreground rounded px-2 py-1 text-xs"
            >
              State
            </TabsTrigger>
          </TabsList>

          <TabsContent value="errors" className="border-border bg-muted/50 rounded border p-2">
            <pre className="max-h-[220px] overflow-auto text-xs whitespace-pre-wrap">{JSON.stringify(form.formState.errors, null, 2)}</pre>
          </TabsContent>

          <TabsContent value="values" className="border-border bg-background rounded border p-2">
            <pre className="max-h-[220px] overflow-auto text-xs whitespace-pre-wrap">{JSON.stringify(form.getValues(), null, 2)}</pre>
          </TabsContent>

          <TabsContent value="defaultValues" className="border-border bg-background rounded border p-2">
            <pre className="max-h-[220px] overflow-auto text-xs whitespace-pre-wrap">
              {JSON.stringify(form.formState.defaultValues, null, 2)}
            </pre>
          </TabsContent>

          <TabsContent value="dirtyFields" className="border-border bg-background rounded border p-2">
            <pre className="max-h-[220px] overflow-auto text-xs whitespace-pre-wrap">
              {JSON.stringify(form.formState.dirtyFields, null, 2)}
            </pre>
          </TabsContent>

          <TabsContent value="state" className="border-border bg-background rounded border p-2">
            <ul className="space-y-0.5">
              <li>
                <strong>isDirty:</strong> {String(form.formState.isDirty)}
              </li>
              <li>
                <strong>isValid:</strong> {String(form.formState.isValid)}
              </li>
              <li>
                <strong>isSubmitting:</strong> {String(form.formState.isSubmitting)}
              </li>
              <li>
                <strong>isSubmitted:</strong> {String(form.formState.isSubmitted)}
              </li>
              <li>
                <strong>isSubmitSuccessful:</strong> {String(form.formState.isSubmitSuccessful)}
              </li>
              <li>
                <strong>isLoading:</strong> {String(form.formState.isLoading)}
              </li>
              <li>
                <strong>submitCount:</strong> {form.formState.submitCount}
              </li>
            </ul>
          </TabsContent>
        </Tabs>
      </PopoverContent>
    </Popover>
  );
}

function flattenErrors(errors: FieldErrors, prefix = ""): string[] {
  const result: string[] = [];
  for (const key in errors) {
    const err = errors[key];
    if (!err) continue;

    const path = prefix ? `${prefix}.${key}` : key;

    const message = err.message;
    if (message !== undefined) {
      const messageAsString = typeof message === "string" ? message : JSON.stringify(message);
      result.push(`${path}: ${messageAsString}`);
    }

    if (typeof err === "object" && !("ref" in err)) {
      const child = err;
      if (typeof child === "object") {
        result.push(...flattenErrors(child as FieldErrors, path));
      }
    }
  }
  return result;
}
