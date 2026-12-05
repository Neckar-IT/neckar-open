import { DropdownMenuItem } from "@neckar-hub/typescript-react-ui/actions";
import { CircleUserRoundIcon } from "lucide-react";
import { useAccountConsoleUrl } from "../context/AccountConsoleContext";
import { useEmbeddedTranslation } from "../localization/useEmbeddedTranslation";

/**
 * Menu entry that opens the Keycloak Account Console in a new tab, so the application keeps its state. Renders nothing
 * when the product manages accounts itself.
 */
export function AccountConsoleMenuItem(): React.ReactElement | null {
  const { t } = useEmbeddedTranslation();
  const accountConsoleUrl = useAccountConsoleUrl();

  if (accountConsoleUrl === null) {
    return null;
  }

  return (
    <DropdownMenuItem asChild>
      <a href={accountConsoleUrl} target="_blank" rel="noopener noreferrer">
        <CircleUserRoundIcon />
        <span>{t("userMenu.manageAccount")}</span>
      </a>
    </DropdownMenuItem>
  );
}
