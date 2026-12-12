import { useCallback, useState } from "react";

/**
 * Whether the element of the returned ref has a CSS `display` other than `none`, read before the first paint; `undefined` while unmounted.
 * A `ResizeObserver` reports a change only when the box appears, disappears or resizes, so a displayed element needs a width above 0.
 */
export function useIsDisplayed<ElementType extends Element>(): [(element: ElementType) => () => void, boolean | undefined] {
  const [displayed, setDisplayed] = useState<boolean>();

  const observeElement = useCallback((element: ElementType) => {
    const readElement = (): void => {
      setDisplayed(getComputedStyle(element).display !== "none");
    };
    readElement();
    // No `flushSync`: a change rendered inside the callback that toggles the page scrollbar resizes the element again, a
    // "ResizeObserver loop" error.
    const observer = new ResizeObserver(readElement);
    observer.observe(element);
    return () => {
      observer.disconnect();
      setDisplayed(undefined);
    };
  }, []);

  return [observeElement, displayed];
}
