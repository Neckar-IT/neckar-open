import { cn } from "cn";
import { StarIcon } from "lucide-react";

interface RatingStarsProps {
  rating: number;
  className?: string;
  "data-slot"?: string;
}

/**
 * Displays a rating as 5 star icons, filled up to the given rating value.
 */
export function RatingStars({ rating, className, "data-slot": dataSlot = "rating-stars" }: RatingStarsProps): React.ReactElement {
  return (
    <span data-slot={dataSlot} className={cn("inline-flex gap-0.5", className)}>
      {Array.from({ length: 5 }, (_, i) => (
        <StarIcon key={i} className={`size-4 ${i < rating ? "fill-state-warning text-state-warning" : "text-muted-foreground/30"}`} />
      ))}
    </span>
  );
}
