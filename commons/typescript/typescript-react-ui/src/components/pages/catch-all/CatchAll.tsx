/**
 * Imports
 */

import { cn } from "cn";
import { ArrowLeftIcon } from "lucide-react";
import { useNavigate } from "react-router";
import { Button } from "../../primitives/button";

interface CatchAllProps {
  className?: string;
  "data-slot"?: string;
}

/**
 * 404 Error Page (Catch All)
 */
export function CatchAll({ className, "data-slot": dataSlot = "catch-all" }: CatchAllProps): React.ReactElement {
  const navigate = useNavigate();

  return (
    <div data-slot={dataSlot} className={cn("flex h-screen w-full items-center justify-center", className)}>
      <div className="flex w-11/12 max-w-sm flex-col items-center gap-6">
        <h1 className="text-9xl font-extralight">404</h1>
        <div className="flex flex-col items-center gap-2 text-center">
          <p className="text-lg font-semibold">Die angeforderte Seite konnte nicht gefunden werden!</p>
          <p className="text-muted-foreground text-sm">Möglicherweise sind Sie einem fehlerhaften Link gefolgt.</p>
        </div>
        <Button variant="outline" onClick={() => navigate(-1)}>
          <ArrowLeftIcon />
          <span>Zurück</span>
        </Button>
      </div>
    </div>
  );
}
