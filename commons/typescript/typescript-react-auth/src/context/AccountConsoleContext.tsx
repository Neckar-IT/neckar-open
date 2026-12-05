import { createContext, useContext } from "react";

const AccountConsoleContext = createContext<string | null>(null);

/** Holds `accountConsoleUrl` of the `GET /me` answer; null when the product manages accounts itself. */
export function AccountConsoleContextProvider({
  accountConsoleUrl,
  children,
}: {
  accountConsoleUrl: string | null;
  children: React.ReactNode;
}): React.ReactElement {
  return <AccountConsoleContext value={accountConsoleUrl}>{children}</AccountConsoleContext>;
}

/** Where the signed-in user changes password, name and email address: the Keycloak Account Console of the realm. */
export function useAccountConsoleUrl(): string | null {
  return useContext(AccountConsoleContext);
}
