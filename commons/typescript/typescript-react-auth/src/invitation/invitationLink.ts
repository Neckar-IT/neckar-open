import { InvitationQueryParam } from "./pendingInvitationToken";

/** The link that `captureInvitationTokenFromUrl` reads the token of an invitation from. */
export function invitationLink(origin: string, token: string): string {
  const url = new URL("/", origin);
  url.searchParams.set(InvitationQueryParam, token);
  return url.toString();
}
