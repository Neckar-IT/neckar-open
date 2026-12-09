import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { HighlightText } from "@neckar-hub/typescript-react-ui/text";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";

export const UserFirstName = entityPropertyRenderer("user")<UserDetails>({
  displayName: "UserFirstName",
  render: ({ entity }) => <HighlightText text={entity.firstName} />,
});
