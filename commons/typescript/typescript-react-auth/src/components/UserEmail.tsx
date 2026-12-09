import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { HighlightText } from "@neckar-hub/typescript-react-ui/text";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";

export const UserEmail = entityPropertyRenderer("user")<UserDetails>({
  displayName: "UserEmail",
  render: ({ entity }) => (entity.email == null ? null : <HighlightText text={entity.email} />),
});
