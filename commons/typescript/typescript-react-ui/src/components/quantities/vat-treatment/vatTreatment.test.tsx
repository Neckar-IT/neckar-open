import { render, screen } from "@test/test-utils";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { SelectVatTreatment, VatTreatmentOutput } from "./vatTreatment";

describe("VatTreatmentOutput", () => {
  it("should render a standard rate as its percentage", () => {
    render(<VatTreatmentOutput data-testid="vat-treatment-output" value={{ type: "S", rate: 0.19 }} />);
    expect(screen.getByTestId("vat-treatment-output")).toHaveTextContent("19 %");
    expect(screen.getByTestId("vat-treatment-output")).not.toHaveTextContent("(S)");
  });

  it("should append a category code other than S", () => {
    render(<VatTreatmentOutput data-testid="vat-treatment-output" value={{ type: "Z" }} />);
    expect(screen.getByTestId("vat-treatment-output")).toHaveTextContent("0 % (Z)");
  });

  it("should append the code of an exempt and a reverse-charge category", () => {
    render(<VatTreatmentOutput data-testid="exempt" value={{ type: "E" }} />);
    render(<VatTreatmentOutput data-testid="reverse-charge" value={{ type: "AE" }} />);
    expect(screen.getByTestId("exempt")).toHaveTextContent("0 % (E)");
    expect(screen.getByTestId("reverse-charge")).toHaveTextContent("0 % (AE)");
  });

  it("should render no value without a treatment", () => {
    render(<VatTreatmentOutput data-testid="vat-treatment-output" value={null} />);
    expect(screen.getByTestId("vat-treatment-output")).toHaveTextContent("-");
  });
});

describe("SelectVatTreatment", () => {
  it("should offer the treatments of a German business and report the picked one", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    render(<SelectVatTreatment value={null} onChange={onChange} />);

    await user.click(screen.getByRole("combobox"));
    expect(screen.getAllByRole("option").map((option) => option.textContent)).toEqual(["19 %", "7 %", "0 % (Z)", "0 % (E)", "0 % (AE)"]);
    await user.click(screen.getByRole("option", { name: "0 % (AE)" }));

    expect(onChange).toHaveBeenCalledExactlyOnceWith({ type: "AE" });
  });

  it("should mark the option equal to the value as selected", async () => {
    const user = userEvent.setup();
    render(<SelectVatTreatment value={{ type: "S", rate: 0.07 }} onChange={vi.fn()} />);

    await user.click(screen.getByRole("combobox"));

    expect(screen.getByRole("option", { name: "7 %" })).toHaveAttribute("aria-selected", "true");
  });
});
