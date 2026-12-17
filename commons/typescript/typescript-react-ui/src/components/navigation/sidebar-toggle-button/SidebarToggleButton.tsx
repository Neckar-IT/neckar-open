import { cn } from "cn";
import { PanelLeftCloseIcon, PanelLeftOpenIcon } from "lucide-react";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { Button } from "../../primitives/button";
import { useSidebar } from "../../primitives/sidebar";

interface SidebarToggleButtonProps {
  className?: string;
  "data-slot"?: string;
}

/**
 * Icon Button to toggle the sidebar between expanded and collapsed states. The button displays an appropriate icon and label based on the current state of the sidebar.
 */
export function SidebarToggleButton({
  className,
  "data-slot": dataSlot = "sidebar-toggle-button",
}: SidebarToggleButtonProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const { state, toggleSidebar } = useSidebar();

  return (
    <Button data-slot={dataSlot} className={cn("h-7 w-7", className)} size="icon" variant="ghost" onClick={toggleSidebar}>
      {state === "expanded" ? (
        <>
          <PanelLeftCloseIcon className="h-4 w-4" />
          <span className="sr-only">{t("sidebarToggleButton.collapse")}</span>
        </>
      ) : (
        <>
          <PanelLeftOpenIcon className="h-4 w-4" />
          <span className="sr-only">{t("sidebarToggleButton.expand")}</span>
        </>
      )}
    </Button>
  );
}
