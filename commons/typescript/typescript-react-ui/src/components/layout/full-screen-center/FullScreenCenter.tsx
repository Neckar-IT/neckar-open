import { cn } from "cn";

interface FullScreenCenterProps extends React.PropsWithChildren {
  className?: string;
  "data-slot"?: string;
  "data-testid"?: string;
}

/**
 * Screen-height area centering its content - the layout of every screen that stands in for the
 * application: auth loading and error states, login and registration cards.
 */
export function FullScreenCenter({
  children,
  className,
  "data-slot": dataSlot = "full-screen-center",
  "data-testid": dataTestId,
}: FullScreenCenterProps): React.ReactElement {
  return (
    <div data-slot={dataSlot} className={cn("flex h-screen items-center justify-center", className)} data-testid={dataTestId}>
      {children}
    </div>
  );
}
