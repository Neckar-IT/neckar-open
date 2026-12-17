/**
 * Imports
 */

import { cn } from "cn";
import { CornerDownLeftIcon } from "lucide-react";
import { type KeyboardEvent, type ReactElement, useState } from "react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { Button } from "../../primitives/button";
import { TextInput } from "../text-input";

/**
 * Prop Types
 */

interface AddEntryPairInputProps {
  firstLabel: string;
  secondLabel: string;
  /** Writes the trimmed pair; returns the problem of the pair, such as an unknown key, or null once it wrote. */
  onSubmit: (first: string | null, second: string | null) => string | null;
  onCancel: () => void;
  firstClassName?: string;
  className?: string;
  "data-slot"?: string;
}

/**
 * Two inputs side by side that add one entry with Enter or the ↵ button and close on Escape and when the focus leaves them empty;
 * the first input has the focus.
 */
export function AddEntryPairInput({
  firstLabel,
  secondLabel,
  onSubmit,
  onCancel,
  firstClassName = "w-28",
  className,
  "data-slot": dataSlot = "add-entry-pair-input",
}: AddEntryPairInputProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const [first, setFirst] = useState<string | null>(null);
  const [second, setSecond] = useState<string | null>(null);
  const [problem, setProblem] = useState<string | null>(null);
  const submit = () => {
    const found = onSubmit(first?.trim() || null, second?.trim() || null);
    setProblem(found);
    if (found === null) {
      setFirst(null);
      setSecond(null);
    }
  };
  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === "Escape") {
      event.stopPropagation();
      onCancel();
    }
    if (event.key === "Enter") {
      event.preventDefault();
      submit();
    }
  };
  return (
    <div
      data-slot={dataSlot}
      className={cn("flex flex-col gap-1", className)}
      onBlur={(event) => {
        if ((first?.trim() ?? "") === "" && (second?.trim() ?? "") === "" && !event.currentTarget.contains(event.relatedTarget)) {
          onCancel();
        }
      }}
    >
      <div className="flex min-w-0 items-center gap-1">
        <TextInput
          aria-label={firstLabel}
          autoFocus={true}
          className={cn("shrink-0", firstClassName)}
          onChange={(value) => {
            setFirst(value);
            setProblem(null);
          }}
          onKeyDown={onKeyDown}
          placeholder={firstLabel}
          size="sm"
          value={first}
        />
        <TextInput
          aria-label={secondLabel}
          className="min-w-0 flex-1"
          onChange={(value) => {
            setSecond(value);
            setProblem(null);
          }}
          onKeyDown={onKeyDown}
          placeholder={secondLabel}
          size="sm"
          value={second}
        />
        <Button
          aria-label={`${t("addEntryInput.add")}: ${secondLabel}`}
          className="text-muted-foreground shrink-0"
          onClick={submit}
          size="icon-xs"
          title={t("addEntryInput.addTitle")}
          variant="ghost"
        >
          <CornerDownLeftIcon />
        </Button>
      </div>
      {problem === null ? null : <span className="text-destructive text-[11px]">{problem}</span>}
    </div>
  );
}
