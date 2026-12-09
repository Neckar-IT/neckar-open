import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { Avatar, AvatarFallback, AvatarImage } from "@neckar-hub/typescript-react-ui/media";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";
import { formatUserName } from "./formatUserName";

/**
 * The user's picture, falling back to the initials of their name.
 */
export const UserAvatar = entityPropertyRenderer("user")<UserDetails>({
  displayName: "UserAvatar",
  baseClassName: "inline-flex shrink-0",
  render: ({ entity }) => {
    const { t } = useEmbeddedTranslation();
    const fullName = formatUserName(entity, entity.loginName);
    const initials = `${entity.firstName.charAt(0).toUpperCase()}${entity.lastName.charAt(0).toUpperCase()}`;

    return (
      <Avatar className="h-8 w-8 rounded-full">
        <AvatarImage alt={t({ key: "userMenu.avatarAlt", options: { name: fullName } })} src={entity.avatarUrl ?? undefined} />
        <AvatarFallback>{initials}</AvatarFallback>
      </Avatar>
    );
  },
});
