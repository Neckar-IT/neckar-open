import { Button, DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@neckar-hub/typescript-react-ui/actions";
import { isDefined } from "@neckar-hub/typescript-utils/lang";
import { EllipsisVerticalIcon } from "lucide-react";
import type { Action } from "./Action";
import { useActionState } from "./useActionState";

interface ActionsDropdownProps {
  /** The menu items in their order; the menu leaves out a hidden one. */
  actions: readonly Action[];
  className?: string;
  "data-slot"?: string;
  /** The accessible name of the trigger button. */
  triggerLabel?: string;
  /** The variant of the trigger button. */
  triggerVariant?: "ghost" | "outline";
}

/**
 * Dropdown menu grouping several `Action`s behind a single trigger button. Renders nothing when every action is hidden, so a
 * menu without a visible item never shows its trigger.
 */
export function ActionsDropdown({
  actions,
  className,
  "data-slot": dataSlot = "actions-dropdown",
  triggerLabel,
  triggerVariant = "ghost",
}: ActionsDropdownProps): React.ReactElement | null {
  const visibleActions = actions.filter((action) => action.hidden !== true);
  if (visibleActions.length === 0) {
    return null;
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button data-slot={dataSlot} variant={triggerVariant} size="icon" className={className} aria-label={triggerLabel}>
          <EllipsisVerticalIcon />
        </Button>
      </DropdownMenuTrigger>
      {/* The menu takes the width of its longest item instead of the icon trigger's; only a label longer than `max-w-xs` wraps. */}
      <DropdownMenuContent className="w-max max-w-xs">
        {visibleActions.map((action, index) => (
          // An item derives everything from its action, so the index identifies it.
          <ActionsDropdownItem key={index} action={action} />
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

interface ActionsDropdownItemProps {
  action: Action;
}

/**
 * Single `Action` rendered as an item inside an `ActionsDropdown`. A disabled item names its reason below the label, because a
 * disabled menu item receives no hover for a tooltip.
 */
function ActionsDropdownItem({ action }: ActionsDropdownItemProps): React.ReactElement {
  const state = useActionState(action);

  // DropdownMenuItem only supports "default" | "destructive", map other variants to default
  const dropdownVariant = action.variant === "destructive" ? "destructive" : undefined;

  return (
    <DropdownMenuItem onSelect={action.onTrigger} variant={dropdownVariant} disabled={state.blocked}>
      {action.icon}
      {state.disabled && isDefined(state.disabledReason) ? (
        <span className="flex flex-col">
          <span>{action.label}</span>
          <span className="text-muted-foreground text-xs">{state.disabledReason}</span>
        </span>
      ) : (
        action.label
      )}
    </DropdownMenuItem>
  );
}
