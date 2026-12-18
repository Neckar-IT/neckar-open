import { entityPropertyRenderer } from "@neckar-hub/typescript-react-ui/data-display";
import { HighlightText } from "@neckar-hub/typescript-react-ui/text";
import type { MemberView } from "@neckar-hub/typescript-utils/openapi-types";

/** The member's name as the backend composes it from first and last name, else the email address. */
export const MemberDisplayName = entityPropertyRenderer("member")<MemberView>({
  displayName: "MemberDisplayName",
  render: ({ entity }) => <HighlightText text={entity.displayName} />,
});
