/**
 * Imports
 */

import { cn } from "cn";
import { type ChangeEventHandler, useRef } from "react";
import { ClearButton } from "../../actions/clear-button";

/**
 * Prop Types
 */

interface TextareaProps extends Omit<React.ComponentProps<"textarea">, "value" | "defaultValue" | "onChange"> {
  onChange: (value: string | null) => void;
  value: string | null | undefined;
  isInvalid?: boolean;
  resizable?: boolean;
  "data-slot"?: string;
}

/**
 * Multi-line text input with null-as-empty normalization, optional resize handle and, like `TextInput`, a clear button
 * while it holds text; [className] styles the bordered frame around the text and the button.
 */

export function Textarea({
  value,
  onChange,
  isInvalid,
  className,
  resizable = false,
  disabled,
  "data-slot": dataSlot = "textarea",
  ...rest
}: TextareaProps): React.ReactElement {
  const frame = useRef<HTMLDivElement>(null);
  const sanitizedValue = value ?? "";
  const handleChange: ChangeEventHandler<HTMLTextAreaElement> = (event) => {
    const newValue = event.target.value;
    if (newValue === "") {
      onChange(null);
    } else {
      onChange(newValue);
    }
  };
  const handleClear = () => {
    onChange(null);
    frame.current?.querySelector("textarea")?.focus();
  };

  return (
    <div
      data-slot={dataSlot}
      ref={frame}
      className={cn(
        "border-input bg-background ring-offset-background focus-within:ring-ring flex min-h-20 w-full items-start overflow-hidden rounded-md border text-sm focus-within:ring-2",
        { "border-destructive focus-within:ring-destructive/30": isInvalid, "border-border/50 opacity-50": disabled },
        className,
      )}
    >
      <textarea
        value={sanitizedValue}
        onChange={handleChange}
        disabled={disabled}
        className={cn(
          "placeholder:text-muted-foreground min-w-0 flex-1 self-stretch bg-transparent px-3 py-2 focus-visible:outline-hidden disabled:cursor-not-allowed",
          { "resize-none": !resizable },
        )}
        {...rest}
      />
      {sanitizedValue === "" ? null : <ClearButton className="size-8 shrink-0" disabled={disabled} onClick={handleClear} />}
    </div>
  );
}
