import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { HighlightText } from "@neckar-hub/typescript-react-ui/text";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";
import { formatUserName } from "./formatUserName";
import { UserEmail } from "./UserEmail";

/**
 * The user's name above their email address; the email is omitted when the account has none.
 */
export const UserNameEmail = entityPropertyRenderer("user")<UserDetails>({
  displayName: "UserNameEmail",
  baseClassName: "grid text-left text-sm leading-tight",
  render: ({ entity }) => (
    <>
      <span className="truncate font-semibold">
        <HighlightText text={formatUserName(entity, entity.loginName)} />
      </span>
      {entity.email ? <UserEmail className="truncate text-xs font-normal" user={entity} /> : undefined}
    </>
  ),
});
