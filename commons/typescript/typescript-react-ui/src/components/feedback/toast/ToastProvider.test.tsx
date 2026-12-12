import { act, render, screen, within } from "@test/test-utils";
import { afterEach, describe, expect, it } from "vitest";
import { toast } from "./toast";
import { ToastProvider } from "./ToastProvider";

afterEach(() => {
  act(() => {
    toast.dismiss();
  });
});

describe("ToastProvider", () => {
  it("passes the theme and the close button through to every toast", async () => {
    render(<ToastProvider closeButton={true} theme="dark" />);

    act(() => {
      toast("GL-4965 is already in main");
    });

    const message = await screen.findByText("GL-4965 is already in main");
    expect(document.querySelector("[data-sonner-toaster]")).toHaveAttribute("data-sonner-theme", "dark");
    // The test files share one worker, so the toaster can still show a toast another file raised.
    const ownToast = message.closest<HTMLElement>("[data-sonner-toast]");
    if (ownToast === null) {
      throw new Error("The message is outside a sonner toast");
    }
    expect(within(ownToast).getByRole("button", { name: "Close toast" })).toBeInTheDocument();
  });

  it("draws the toast in the colors of the theme tokens", async () => {
    render(<ToastProvider style={{ zIndex: 7 }} />);

    act(() => {
      toast("Saved");
    });

    await screen.findByText("Saved");
    const toaster = document.querySelector<HTMLElement>("[data-sonner-toaster]");
    expect(toaster?.style.getPropertyValue("--normal-bg")).toBe("var(--popover)");
    expect(toaster?.style.getPropertyValue("--normal-text")).toBe("var(--popover-foreground)");
    expect(toaster?.style.getPropertyValue("--normal-border")).toBe("var(--border)");
    expect(toaster?.style.zIndex).toBe("7");
  });
});
