import { cn } from "cn";
import { useEmbeddedTranslation } from "../../localization/useEmbeddedTranslation";

interface AddConditionsLabelProps {
  className?: string;
  "data-slot"?: string;
}

/**
 * Empty-state call to action for entities without conditions data.
 *
 * Renders the localized "add conditions now" text. Meant to be wrapped in a routing link that
 * points to the conditions-timeline creation route, replacing the bare NoValue placeholder.
 */
export function AddConditionsLabel({
  className,
  "data-slot": dataSlot = "add-conditions-label",
}: AddConditionsLabelProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  return (
    <span data-slot={dataSlot} className={cn("text-primary", className)}>
      {t("conditionsSummary.addNow")}
    </span>
  );
}
