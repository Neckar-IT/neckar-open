/**
 * Imports
 */

import { cn } from "cn";
import { CornerDownLeftIcon } from "lucide-react";
import { type KeyboardEvent, type ReactElement, useId, useState } from "react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { Button } from "../../primitives/button";
import { TextInput } from "../text-input";

/**
 * Prop Types
 */

interface AddEntryInputProps {
  placeholder: string;
  /** Called with the trimmed text on Enter or the ↵ button; the input clears afterwards. */
  onSubmit: (text: string) => void;
  onCancel?: () => void;
  autoFocus?: boolean;
  className?: string;
  "data-slot"?: string;
  /** The texts the input completes, the most used first; the list below the input shows those that contain the typed text. */
  suggestions?: readonly string[];
}

/** The most suggestions the list below the input shows. */
const MaximumSuggestions = 8;

/** The [suggestions] that contain [text], ignoring case: those that start with it first, each group in the order given. */
export function matchingSuggestions(suggestions: readonly string[], text: string): readonly string[] {
  const typed = text.trim().toLowerCase();
  const starting = suggestions.filter((suggestion) => suggestion.toLowerCase().startsWith(typed));
  const containing = suggestions.filter(
    (suggestion) => !suggestion.toLowerCase().startsWith(typed) && suggestion.toLowerCase().includes(typed),
  );
  return [...starting, ...containing].slice(0, MaximumSuggestions);
}

/**
 * One input line that adds something with Enter or its ↵ button and stays open for the next entry; it closes on Escape and when
 * the focus leaves it empty. With [AddEntryInputProps.suggestions] it completes the text: the arrow keys choose a suggestion, Enter or a
 * click adds it, Tab takes it into the input.
 */
export function AddEntryInput({
  placeholder,
  onSubmit,
  onCancel,
  autoFocus = false,
  className = "",
  suggestions = [],
  "data-slot": dataSlot = "add-entry-input",
}: AddEntryInputProps): ReactElement {
  const { t } = useEmbeddedTranslation();
  const [text, setText] = useState<string | null>(null);
  const [chosen, setChosen] = useState(-1);
  const listId = useId();
  const trimmed = text?.trim() ?? "";
  const matches = matchingSuggestions(suggestions, trimmed);
  const highlighted = matches[chosen] ?? null;
  const add = (value: string) => {
    if (value.trim() !== "") {
      onSubmit(value.trim());
      setText(null);
      setChosen(-1);
    }
  };
  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === "Escape") {
      setText(null);
      onCancel?.();
    }
    if (event.key === "Enter") {
      add(highlighted ?? trimmed);
    }
    if (event.key === "ArrowDown" && matches.length > 0) {
      event.preventDefault();
      setChosen((chosen + 1) % matches.length);
    }
    if (event.key === "ArrowUp" && matches.length > 0) {
      event.preventDefault();
      setChosen(chosen <= 0 ? matches.length - 1 : chosen - 1);
    }
    const completion = highlighted ?? (matches.length === 1 ? matches[0] : undefined);
    if (event.key === "Tab" && completion !== undefined && completion !== trimmed) {
      event.preventDefault();
      setText(completion);
      setChosen(-1);
    }
  };
  return (
    <div
      data-slot={dataSlot}
      className={cn("relative flex min-w-0 items-center gap-1", className)}
      onBlur={(event) => {
        if (trimmed === "" && !event.currentTarget.contains(event.relatedTarget)) {
          onCancel?.();
        }
      }}
    >
      <TextInput
        aria-activedescendant={highlighted === null ? undefined : `${listId}-${chosen}`}
        aria-autocomplete={suggestions.length === 0 ? undefined : "list"}
        aria-controls={matches.length === 0 ? undefined : listId}
        aria-expanded={suggestions.length === 0 ? undefined : matches.length > 0}
        aria-label={placeholder}
        autoFocus={autoFocus}
        className="min-w-0 flex-1"
        onChange={(value) => {
          setText(value);
          setChosen(-1);
        }}
        onKeyDown={onKeyDown}
        placeholder={placeholder}
        role={suggestions.length === 0 ? undefined : "combobox"}
        size="sm"
        value={text}
      />
      <Button
        aria-label={`${t("addEntryInput.add")}: ${placeholder}`}
        className="text-muted-foreground shrink-0"
        disabled={trimmed === ""}
        onClick={() => add(trimmed)}
        size="icon-xs"
        title={t("addEntryInput.addTitle")}
        variant="ghost"
      >
        <CornerDownLeftIcon />
      </Button>
      {matches.length === 0 ? null : (
        <div
          aria-label={`${t("addEntryInput.suggestions")}: ${placeholder}`}
          className="bg-popover border-border absolute top-full left-0 z-20 mt-1 flex max-w-full min-w-40 flex-col rounded-md border py-1 shadow-lg"
          id={listId}
          role="listbox"
        >
          {matches.map((match, position) => (
            <div
              aria-selected={position === chosen}
              className={cn(
                "cursor-pointer truncate px-2 py-0.5 text-xs",
                position === chosen ? "bg-accent text-accent-foreground" : "text-muted-foreground hover:bg-accent",
              )}
              id={`${listId}-${position}`}
              key={match}
              // The input keeps the focus, so a click adds the suggestion and the list stays for the next entry.
              onMouseDown={(event) => {
                event.preventDefault();
                add(match);
              }}
              role="option"
              tabIndex={-1}
            >
              {match}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
