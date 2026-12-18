import { DropdownMenuItem } from "@neckar-hub/typescript-react-ui/actions";
import { Loader2Icon, LogOutIcon } from "lucide-react";
import { useUser } from "../context/UserContext";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";

export interface LogoutMenuItemProps {
  logout: () => void;
  isPending: boolean;
}

/**
 * Menu entry that signs the user out through [logout]. Renders nothing for a fixed user: a demo stage runs every request
 * as that user, so there is no session to end.
 */
export function LogoutMenuItem({ logout, isPending }: LogoutMenuItemProps): React.ReactElement | null {
  const { t } = useEmbeddedTranslation();
  const user = useUser();

  if (user.fixedUser) {
    return null;
  }

  return (
    <DropdownMenuItem disabled={isPending} onSelect={() => logout()}>
      {isPending ? <Loader2Icon className="animate-spin" /> : <LogOutIcon />}
      <span>{t("userMenu.logout")}</span>
    </DropdownMenuItem>
  );
}
