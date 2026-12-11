import type { TaskStatus } from "@neckar-hub/typescript-utils/openapi-types";
import { render, screen } from "@test/test-utils";
import { describe, expect, it } from "vitest";
import { TaskStatusBadge } from "./TaskStatusBadge";

describe("TaskStatusBadge", () => {
  it.each<[TaskStatus, string, string, string]>([
    ["Open", "Open", "text-muted-foreground", "lucide-circle"],
    ["Assigned", "Assigned", "text-muted-foreground", "lucide-circle-user"],
    ["InProgress", "In progress", "text-primary", "lucide-circle-play"],
    ["Completed", "Completed", "text-state-success", "lucide-circle-check"],
  ])("shows %s as %s in its tone with its icon", (status, text, toneClass, iconClass) => {
    render(<TaskStatusBadge status={status} variant="with-text" />);

    const badge = screen.getByText(text).parentElement;
    expect(badge).toHaveClass(toneClass);
    expect(badge?.querySelector(`svg.${iconClass}`)).not.toBeNull();
  });

  it("shows the status as tooltip in the icon variant", () => {
    const { container } = render(<TaskStatusBadge status="Assigned" />);

    expect(container.querySelector("[data-slot=badge]")).toHaveAttribute("title", "Assigned");
  });
});
