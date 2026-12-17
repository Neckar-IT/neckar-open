/**
 * Imports
 */

import { cn } from "cn";
import { Trash2Icon } from "lucide-react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { Button } from "../../primitives/button";

/**
 * Prop Types
 */

interface DeleteButtonProps {
  /** What the button deletes, such as `the objective`. */
  subject: string;
  /** What happens to the rest, such as `its children move to its parent`. */
  consequence: string;
  /** Whether the button asks for the second click. */
  asking: boolean;
  onAsking: (asking: boolean) => void;
  onDelete: () => void;
  className?: string;
  "data-slot"?: string;
}

/**
 * Trash icon button that deletes in two clicks without a dialog: the first click asks, the second deletes, leaving the asking
 * button cancels. [asking] is controlled, so a menu entry can ask as well.
 */

export function DeleteButton({
  subject,
  consequence,
  asking,
  onAsking,
  onDelete,
  className,
  "data-slot": dataSlot = "delete-button",
}: DeleteButtonProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  return asking ? (
    // Its own key mounts the asking button anew, so autoFocus moves the focus also when a menu asked instead of a click.
    <Button
      data-slot={dataSlot}
      autoFocus={true}
      className={className}
      key="asking"
      onBlur={() => onAsking(false)}
      onClick={onDelete}
      size="xs"
      title={`${t("deleteButton.confirmTitle")} ${subject}; ${consequence}`}
      variant="destructive"
    >
      <Trash2Icon />
      {t("deleteButton.ask")}
    </Button>
  ) : (
    <Button
      data-slot={dataSlot}
      aria-label={`${t("deleteButton.label")} ${subject}`}
      className={cn("text-muted-foreground hover:text-destructive", className)}
      key="idle"
      onClick={() => onAsking(true)}
      size="icon-xs"
      title={`${t("deleteButton.label")} ${subject}; ${consequence}`}
      variant="ghost"
    >
      <Trash2Icon />
    </Button>
  );
}
