import type { Meta, StoryObj } from "@storybook/react-vite";
import { BookOpenIcon } from "lucide-react";
import { MemoryRouter } from "react-router";
import { SidebarHeader, SidebarProvider } from "../../primitives/sidebar";
import { SidebarBrandHeader } from "./SidebarBrandHeader";

const meta = {
  title: "Navigation / SidebarBrandHeader",
  component: SidebarBrandHeader,
} satisfies Meta;

export default meta;

export const IconAndName: StoryObj = {
  render: () => (
    <MemoryRouter>
      <SidebarProvider>
        <SidebarHeader className="w-64">
          <SidebarBrandHeader icon={<BookOpenIcon />} name="Patterns" />
        </SidebarHeader>
      </SidebarProvider>
    </MemoryRouter>
  ),
};
