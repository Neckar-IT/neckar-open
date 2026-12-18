import { XIcon } from "lucide-react";
import type { ReactNode } from "react";
import { Link } from "react-router";
import { useEmbeddedTranslation } from "../../../localization/useEmbeddedTranslation";
import { SidebarMenu, SidebarMenuButton, SidebarMenuItem, useSidebar } from "../../primitives/sidebar";
import { UnstyledButton } from "../../primitives/unstyled-button";

interface SidebarBrandHeaderProps {
  /** A direct `<svg>` child renders at 32 px; any other node keeps its own size. */
  icon: ReactNode;
  /** The app name beside the icon; without it the header shows the icon alone. */
  name?: ReactNode;
  className?: string;
  "data-slot"?: string;
}

/** Brand at the top of a sidebar: icon and app name as link to `/`, and on mobile the button that closes the sidebar. */
export function SidebarBrandHeader({
  icon,
  name,
  className,
  "data-slot": dataSlot = "sidebar-brand-header",
}: SidebarBrandHeaderProps): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const { isMobile, setOpenMobile } = useSidebar();

  return (
    <SidebarMenu data-slot={dataSlot} className={className}>
      <SidebarMenuItem>
        <SidebarMenuButton asChild className="h-auto min-h-8 p-0 hover:bg-transparent active:bg-transparent" size="lg">
          <div className="flex w-full items-center justify-between gap-2">
            <Link className="flex items-center gap-2" to="/">
              <span className="flex shrink-0 items-center [&>svg]:size-8">{icon}</span>
              {name === undefined ? undefined : <span className="text-sidebar-accent-foreground truncate text-2xl font-bold">{name}</span>}
            </Link>

            {isMobile ? (
              <UnstyledButton aria-label={t("sidebarBrandHeader.closeMenu")} onClick={() => setOpenMobile(false)}>
                <XIcon />
              </UnstyledButton>
            ) : undefined}
          </div>
        </SidebarMenuButton>
      </SidebarMenuItem>
    </SidebarMenu>
  );
}
