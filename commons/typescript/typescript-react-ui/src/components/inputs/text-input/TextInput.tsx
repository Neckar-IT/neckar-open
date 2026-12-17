/**
 * Imports
 */

import { cn } from "cn";
import type { ChangeEventHandler } from "react";
import { InputWrapper, type InputWrapperProps } from "../input-wrapper";

/**
 * Prop Types
 */

export type TextInputProps = Omit<React.InputHTMLAttributes<HTMLInputElement>, "value" | "defaultValue" | "onChange" | "type" | "size"> &
  Omit<InputWrapperProps, "onClear"> & {
    type?: "text" | "email" | "url";
    onChange: (value: string | null) => void;
    value: string | null;
  };

/**
 * Single-line text input (text, email, or url) with a clear button and optional left/right add-ons.
 */

export function TextInput({
  value,
  onChange,
  isInvalid,
  type = "text",
  disabled,
  className,
  customClearIcon,
  addOnLeft,
  addOnRight,
  size = "default",
  "data-slot": dataSlot = "text-input",
  ...rest
}: TextInputProps): React.ReactElement {
  const handleChange: ChangeEventHandler<HTMLInputElement> = (event) => {
    const newValue = event.target.value;
    onChange(newValue === "" ? null : newValue);
  };

  const handleClear = () => {
    onChange(null);
  };

  return (
    <InputWrapper
      data-slot={dataSlot}
      disabled={disabled}
      className={className}
      onClear={handleClear}
      hideClearButton={!value}
      isInvalid={isInvalid}
      customClearIcon={customClearIcon}
      addOnLeft={addOnLeft}
      addOnRight={addOnRight}
      size={size}
    >
      <input
        value={value ?? ""}
        onChange={handleChange}
        type={type}
        disabled={disabled}
        className={cn(
          "placeholder:text-muted-foreground w-full text-sm focus-visible:outline-hidden disabled:cursor-not-allowed",
          size === "sm" ? "px-2 py-1" : "px-3 py-2",
        )}
        {...rest}
      />
    </InputWrapper>
  );
}
