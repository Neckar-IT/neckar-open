import { DropdownMenuSeparator } from "@neckar-hub/typescript-react-ui/actions";
import { useAccountConsoleUrl } from "../context/AccountConsoleContext";
import { useUser } from "../context/UserContext";
import { AccountConsoleMenuItem } from "./AccountConsoleMenuItem";
import { LogoutMenuItem, type LogoutMenuItemProps } from "./LogoutMenuItem";

/**
 * The last group of a user menu: a separator, the Account Console and logout. The separator renders only when an entry
 * follows it; the fixed user of a demo stage without Account Console gets no entry.
 */
export function AccountMenuItems({ logout, isPending }: LogoutMenuItemProps): React.ReactElement | null {
  const user = useUser();
  const accountConsoleUrl = useAccountConsoleUrl();

  if (user.fixedUser && accountConsoleUrl === null) {
    return null;
  }

  return (
    <>
      <DropdownMenuSeparator />
      <AccountConsoleMenuItem />
      <LogoutMenuItem logout={logout} isPending={isPending} />
    </>
  );
}
