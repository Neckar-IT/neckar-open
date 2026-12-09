import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { HighlightText } from "@neckar-hub/typescript-react-ui/text";
import type { UserDetails } from "@neckar-hub/typescript-utils/openapi-types";

export const UserLastName = entityPropertyRenderer("user")<UserDetails>({
  displayName: "UserLastName",
  render: ({ entity }) => <HighlightText text={entity.lastName} />,
});
