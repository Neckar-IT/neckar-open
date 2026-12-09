import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@neckar-hub/typescript-react-ui/actions";
import { Loader2Icon, LogOutIcon } from "lucide-react";
import { useUser } from "../context/UserContext";
import { useKeycloakLogout } from "../hooks/useKeycloakLogout";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import { AccountConsoleMenuItem } from "./AccountConsoleMenuItem";
import { UserAvatar } from "./UserAvatar";
import { UserNameEmail } from "./UserNameEmail";

/**
 * Header user menu: avatar trigger with the signed-in user, the account console and a logout action. For an app whose
 * header is a sidebar, [UserAvatar] and [UserNameEmail] are the parts to compose with.
 */
export function UserMenu(): React.ReactElement {
  const { t } = useEmbeddedTranslation();
  const user = useUser();
  const { logout, isPending } = useKeycloakLogout();

  return (
    <DropdownMenu>
      <DropdownMenuTrigger className="rounded-full">
        <UserAvatar user={user} />
      </DropdownMenuTrigger>

      <DropdownMenuContent align="end" className="min-w-56 rounded-lg" sideOffset={4}>
        <DropdownMenuLabel>
          <UserNameEmail user={user} />
        </DropdownMenuLabel>
        <DropdownMenuSeparator />
        <AccountConsoleMenuItem />
        <DropdownMenuItem disabled={isPending} onSelect={() => logout()}>
          {isPending ? <Loader2Icon className="animate-spin" /> : <LogOutIcon />}
          <span>{t("userMenu.logout")}</span>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
