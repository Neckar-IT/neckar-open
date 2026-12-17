import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "cn";

const buttonBarVariants = cva("flex items-center gap-2", {
  variants: {
    alignment: {
      left: "justify-start",
      center: "justify-center",
      right: "justify-end",
    },
  },
  defaultVariants: {
    alignment: "right",
  },
});

interface ButtonBarProps extends React.PropsWithChildren, VariantProps<typeof buttonBarVariants> {
  className?: string;
  "data-slot"?: string;
}

/**
 * Horizontal bar laying out buttons with configurable alignment.
 */
export function ButtonBar({ children, className, alignment, "data-slot": dataSlot = "button-bar" }: ButtonBarProps): React.ReactElement {
  return (
    <div data-slot={dataSlot} className={cn(buttonBarVariants({ alignment }), className)}>
      {children}
    </div>
  );
}
