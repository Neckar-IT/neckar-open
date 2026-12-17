/**
 * Imports
 */

import { cn } from "cn";
import { PencilIcon } from "lucide-react";
import { type FocusEvent, type KeyboardEvent, type MouseEvent, type ReactElement, type ReactNode, useRef, useState } from "react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { UnstyledButton } from "../../primitives/unstyled-button";
import { TextInput } from "../text-input";
import { Textarea } from "../textarea";

/**
 * Prop Types
 */

interface InlineTextEditProps {
  /** The name of the value, such as `Goal`; the button that starts the edit is `Edit Goal`. */
  label: string;
  /** The stored text the edit starts with; null for a value that is not set. */
  text: string | null;
  /** The value as the page shows it, such as through its property renderer. */
  display: ReactNode;
  /** Writes the trimmed text, null for an empty one; called only for a changed text. */
  onSave: (text: string | null) => void;
  /** Whether the value is one line in a text input whose × clears it and Enter saves; else Enter starts a new line and Ctrl+Enter saves. */
  singleLine?: boolean;
  /** The text that makes the draft invalid, such as `Enter a goal.`; null for a valid draft. */
  problemOf?: (text: string | null) => string | null;
  /** Shown below the input while it is open, such as the count of sentences. */
  hint?: (text: string | null) => ReactNode;
  rows?: number;
  /** Shows [display] without starting an edit, such as while the value loads. */
  disabled?: boolean;
  className?: string;
  "data-slot"?: string;
}

/** Elements in the display whose click keeps its own meaning and starts no edit. */
const InteractiveElements = "a, button, input, label, select, summary, textarea";

/**
 * A value that a click on it or on its pencil button edits in place: the save key of [singleLine] or leaving the input saves,
 * Escape discards. Leaving an invalid draft discards it, the save key on an invalid draft names the problem.
 */
export function InlineTextEdit({
  label,
  text,
  display,
  onSave,
  singleLine = false,
  problemOf = () => null,
  hint,
  rows = 3,
  disabled = false,
  className,
  "data-slot": dataSlot = "inline-text-edit",
}: InlineTextEditProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const [draft, setDraft] = useState<string | null | undefined>(undefined);
  const [problem, setProblem] = useState<string | null>(null);
  const editor = useRef<HTMLDivElement>(null);
  const close = () => {
    setDraft(undefined);
    setProblem(null);
  };
  const save = (value: string | null, leaving: boolean) => {
    const trimmed = value?.trim() ?? "";
    const next = trimmed === "" ? null : trimmed;
    const found = problemOf(next);
    if (found !== null) {
      if (leaving) {
        close();
      } else {
        setProblem(found);
      }
      return;
    }
    if (next !== text) {
      onSave(next);
    }
    close();
  };
  if (draft === undefined) {
    // The display may hold links and checkboxes, which a button must not contain: a click on them keeps its own meaning,
    // and a click that ends a text selection keeps the selection.
    const startUnlessInteractive = (event: MouseEvent<HTMLDivElement>) => {
      const selection = window.getSelection();
      const selecting = selection !== null && !selection.isCollapsed && event.currentTarget.contains(selection.anchorNode);
      const interactive = event.target instanceof Element ? event.target.closest(InteractiveElements) : null;
      if (disabled || selecting || (interactive !== null && event.currentTarget.contains(interactive))) {
        return;
      }
      setDraft(text);
    };
    return (
      <div
        data-slot={dataSlot}
        className={cn(
          "group/inline-text-edit -mx-1 flex w-[calc(100%+0.5rem)] items-start gap-1 rounded px-1",
          !disabled && "hover:bg-accent",
          className,
        )}
      >
        <div className={cn("min-w-0 flex-1", !disabled && "cursor-text")} onClick={startUnlessInteractive}>
          {display}
        </div>
        <UnstyledButton
          aria-label={`${t("inlineTextEdit.edit")} ${label}`}
          className="text-muted-foreground mt-0.5 shrink-0 opacity-0 group-hover/inline-text-edit:opacity-100 focus-visible:opacity-100 disabled:invisible"
          disabled={disabled}
          onClick={() => setDraft(text)}
        >
          <PencilIcon className="size-3.5" />
        </UnstyledButton>
      </div>
    );
  }
  const onKeyDown = (event: KeyboardEvent<HTMLElement>) => {
    if (event.key === "Escape") {
      event.stopPropagation();
      close();
    }
    if (event.key === "Enter" && (singleLine ? !event.shiftKey : event.ctrlKey || event.metaKey)) {
      event.preventDefault();
      save(draft, false);
    }
  };
  const change = (value: string | null) => {
    setDraft(value);
    setProblem(null);
  };
  // The focus moving to the × of the input stays in the edit; the × gives it back to the input.
  const leave = (event: FocusEvent<HTMLDivElement>) => {
    if (!(event.relatedTarget instanceof Node && event.currentTarget.contains(event.relatedTarget))) {
      save(draft, true);
    }
  };
  return (
    <div data-slot={dataSlot} className={cn("flex flex-col gap-1", className)} onBlur={leave} ref={editor}>
      {singleLine ? (
        <TextInput
          aria-label={label}
          autoFocus={true}
          isInvalid={problem !== null}
          onChange={(value) => {
            change(value);
            if (value === null) {
              editor.current?.querySelector("input")?.focus();
            }
          }}
          onKeyDown={onKeyDown}
          size="sm"
          value={draft}
        />
      ) : (
        <Textarea
          aria-label={label}
          autoFocus={true}
          className="min-h-0 text-sm"
          isInvalid={problem !== null}
          onChange={change}
          onKeyDown={onKeyDown}
          rows={rows}
          value={draft}
        />
      )}
      <span className="text-muted-foreground flex justify-between gap-2 text-[11px]">
        <span className={problem === null ? "" : "text-destructive"}>
          {problem ?? t(singleLine ? "inlineTextEdit.singleLineKeys" : "inlineTextEdit.multiLineKeys")}
        </span>
        {hint?.(draft)}
      </span>
    </div>
  );
}
