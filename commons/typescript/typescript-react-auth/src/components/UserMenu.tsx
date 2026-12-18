import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from "@neckar-hub/typescript-react-ui/actions";
import { useUser } from "../context/UserContext";
import { useKeycloakLogout } from "../hooks/useKeycloakLogout";
import { AccountMenuItems } from "./AccountMenuItems";
import { UserAvatar } from "./UserAvatar";
import { UserNameEmail } from "./UserNameEmail";

/**
 * Header user menu: avatar trigger with the signed-in user and the account entries of [AccountMenuItems]. For an app whose
 * header is a sidebar, [UserAvatar], [UserNameEmail] and [AccountMenuItems] are the parts to compose with.
 */
export function UserMenu(): React.ReactElement {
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
        <AccountMenuItems logout={logout} isPending={isPending} />
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
