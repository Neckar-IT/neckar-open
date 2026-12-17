import { PlatformHeader } from "@neckar-hub/typescript-utils/platform-headers";
import { AxiosError, AxiosHeaders, type AxiosResponse, type InternalAxiosRequestConfig } from "axios";

export { disableGcTimer } from "./disableGcTimer";

export interface HttpFailureOptions {
  /** Status of the answer; omitted makes a network error without response. */
  status?: number;
  statusText?: string;
  /** A relative `url` is same-origin. */
  url?: string;
  method?: string;
  /** Body of the response. */
  data?: unknown;
  /** Body of the request. */
  requestData?: unknown;
  /** Sent as response header `NeckarIT-Trace-Id`. */
  traceId?: string;
}

/** The `AxiosError` axios rejects with for a failed request, for a test or a story. */
export function httpFailure(options: HttpFailureOptions = {}): AxiosError {
  const config: InternalAxiosRequestConfig = {
    method: options.method ?? "get",
    url: options.url ?? "/api/example",
    data: options.requestData,
    headers: new AxiosHeaders(),
  };
  if (options.status === undefined) {
    return new AxiosError("Network Error", AxiosError.ERR_NETWORK, config);
  }

  const response: AxiosResponse = {
    status: options.status,
    statusText: options.statusText ?? "",
    data: options.data,
    // axios hands out response header names in lower case.
    headers: options.traceId === undefined ? {} : { [PlatformHeader.TraceId.toLowerCase()]: options.traceId },
    config,
  };
  return new AxiosError(
    `Request failed with status code ${options.status}`,
    options.status >= 500 ? AxiosError.ERR_BAD_RESPONSE : AxiosError.ERR_BAD_REQUEST,
    config,
    undefined,
    response,
  );
}
