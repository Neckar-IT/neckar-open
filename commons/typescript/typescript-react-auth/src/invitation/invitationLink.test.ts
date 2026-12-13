import { beforeEach, describe, expect, it } from "vitest";
import { captureInvitationTokenFromUrl } from "./captureInvitationTokenFromUrl";
import { invitationLink } from "./invitationLink";
import { readPendingInvitationToken } from "./pendingInvitationToken";

describe("invitationLink", () => {
  beforeEach(() => {
    window.sessionStorage.clear();
    window.history.replaceState({}, "", "/");
  });

  it("encodes the reserved characters of the token", () => {
    expect(invitationLink("https://patterns.neckar.it", "a+b/c")).toBe("https://patterns.neckar.it/?invitation=a%2Bb%2Fc");
  });

  it("builds the link captureInvitationTokenFromUrl reads the token from", () => {
    const link = new URL(invitationLink(window.location.origin, "a+b/c"));
    window.history.replaceState({}, "", `${link.pathname}${link.search}`);

    captureInvitationTokenFromUrl();

    expect(readPendingInvitationToken()).toBe("a+b/c");
  });
});
