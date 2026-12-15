/**
 * Cuts [text] in the middle to the longest `start + ellipsis + end` that [fits] accepts, by binary search, so [fits] may
 * measure a rendered width; the ellipsis alone when none fits. A grapheme cluster such as an emoji or a flag is never split.
 */
export function truncateMiddle(text: string, fits: (candidate: string) => boolean, ellipsis: string = "…"): string {
  if (fits(text)) {
    return text;
  }
  const characters = graphemesOf(text);
  const candidate = (kept: number): string => {
    const startLength = Math.floor(kept / 2);
    return characters.slice(0, startLength).join("") + ellipsis + characters.slice(characters.length - (kept - startLength)).join("");
  };
  let fittingKept = 0;
  let tooLongKept = characters.length;
  while (tooLongKept - fittingKept > 1) {
    const kept = Math.floor((fittingKept + tooLongKept) / 2);
    if (fits(candidate(kept))) {
      fittingKept = kept;
    } else {
      tooLongKept = kept;
    }
  }
  return candidate(fittingKept);
}

/** Cuts [text] in the middle to at most [maxLength] grapheme clusters, the ellipsis included; [maxLength] is at least 1. */
export function truncateMiddleToLength(text: string, maxLength: number): string {
  if (maxLength < 1) {
    throw new RangeError(`maxLength is ${maxLength}, and the ellipsis alone needs 1`);
  }
  return truncateMiddle(text, (candidate) => graphemesOf(candidate).length <= maxLength);
}

const graphemeSegmenter = new Intl.Segmenter(undefined, { granularity: "grapheme" });

function graphemesOf(text: string): string[] {
  return Array.from(graphemeSegmenter.segment(text), (part) => part.segment);
}
