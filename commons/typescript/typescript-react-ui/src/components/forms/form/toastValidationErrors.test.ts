import { beforeEach, describe, expect, it, vi } from "vitest";
import { toast } from "../../feedback/toast";
import { toastValidationErrors } from "./toastValidationErrors";

const toastErrorMock = vi.fn();
beforeEach(() => {
  toastErrorMock.mockReset();
  vi.spyOn(toast, "error").mockImplementation(toastErrorMock);
});

describe("toastValidationErrors", () => {
  it("shows one error toast per text", () => {
    toastValidationErrors([{ message: "Titel fehlt" }, { message: "Autor ist nicht bestätigt", linkTo: "/authors/a-1" }]);

    expect(toastErrorMock.mock.calls).toEqual([["Titel fehlt"], ["Autor ist nicht bestätigt"]]);
  });
});
