import { cn } from "cn";
import React from "react";
import { Button } from "../../primitives/button";

/**
 * Horizontal flex container for grouped action buttons, with ToolbarGroup and ToolbarButton sub-components.
 */

export function Toolbar({ className, ...props }: React.ComponentProps<"div">) {
  return <div data-slot="toolbar" className={cn("flex max-w-min items-center gap-2", className)} {...props} />;
}

export function ToolbarGroup({ className, ...props }: React.ComponentProps<"div">) {
  return (
    <div
      data-slot="toolbar-group"
      className={cn("bg-background flex max-w-min divide-x overflow-hidden rounded-md border shadow-md", className)}
      {...props}
    />
  );
}

interface ToolbarButtonProps extends React.ComponentProps<"button"> {
  /** Accessible name and tooltip. Required because a toolbar button carries an icon and no visible text. */
  label: string;
  active?: boolean;
  variant?: "default" | "destructive";
}

export function ToolbarButton({ className, label, active, variant = "default", ...props }: ToolbarButtonProps) {
  return (
    <Button
      data-slot="toolbar-button"
      aria-label={label}
      className={cn(
        "bg-background text-muted-foreground disabled:hover:bg-background disabled:hover:text-muted-foreground flex h-12 w-12 items-center justify-center rounded-none p-0 disabled:opacity-50 [&_svg]:size-6",
        {
          "bg-primary/75 hover:bg-primary/75 disabled:hover:bg-primary/75 text-primary-foreground hover:text-primary-foreground disabled:hover:text-primary-foreground hover:cursor-auto":
            active,
          "text-destructive hover:text-destructive disabled:hover:text-destructive": variant === "destructive",
        },
        className,
      )}
      customIconSize={true}
      title={label}
      variant="ghost"
      {...props}
    />
  );
}
