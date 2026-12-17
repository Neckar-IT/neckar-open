import { AxiosError, isAxiosError } from "axios";
import { describe, expect, it } from "vitest";
import { isSameOriginUnauthorized } from "./isSameOriginUnauthorized";
import { httpFailure } from "./testSupport";

describe("httpFailure", () => {
  it("carries status, response body and request of the failed call", () => {
    const failure = httpFailure({
      status: 403,
      statusText: "Forbidden",
      method: "post",
      url: "/api/tenant/members",
      data: { errorCode: "AUTHZ-1" },
      requestData: { role: "Viewer" },
    });

    expect(isAxiosError(failure)).toBe(true);
    expect(failure.message).toBe("Request failed with status code 403");
    expect(failure.response).toMatchObject({ status: 403, statusText: "Forbidden", data: { errorCode: "AUTHZ-1" } });
    expect(failure.config).toMatchObject({ method: "post", url: "/api/tenant/members", data: { role: "Viewer" } });
  });

  it.each([
    [400, AxiosError.ERR_BAD_REQUEST],
    [499, AxiosError.ERR_BAD_REQUEST],
    [500, AxiosError.ERR_BAD_RESPONSE],
    [503, AxiosError.ERR_BAD_RESPONSE],
  ])("gives status %i the code %s", (status, code) => {
    expect(httpFailure({ status }).code).toBe(code);
  });

  it("puts the trace id into the response header", () => {
    expect(httpFailure({ status: 500, traceId: "0af7651916cd43dd8448eb211c80319c" }).response?.headers).toEqual({
      "neckarit-trace-id": "0af7651916cd43dd8448eb211c80319c",
    });
    expect(httpFailure({ status: 500 }).response?.headers).toEqual({});
  });

  it("is a network error without response when the status is omitted", () => {
    const failure = httpFailure();

    expect(failure.message).toBe("Network Error");
    expect(failure.code).toBe(AxiosError.ERR_NETWORK);
    expect(failure.response).toBeUndefined();
  });

  it("is same-origin for a relative url only", () => {
    expect(isSameOriginUnauthorized(httpFailure({ status: 401, url: "/api/tenant/members" }))).toBe(true);
    expect(isSameOriginUnauthorized(httpFailure({ status: 401, url: "https://other.example/api" }))).toBe(false);
  });
});
