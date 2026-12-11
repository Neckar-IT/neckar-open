/** Kotlin's `isWhitespace` on the JVM without U+001C to U+001F, which `no-control-regex` keeps out of a pattern. */
const kotlinWhitespaceWithoutInformationSeparators = /[\p{Zs}\p{Zl}\p{Zp}\t\n\v\f\r]/u;

/** Kotlin's `Char.isWhitespace` on the JVM for one UTF-16 unit; unlike JavaScript's `\s` it counts U+001C to U+001F and leaves out U+FEFF. */
export function isKotlinWhitespace(unit: string): boolean {
  if (unit.length !== 1) throw new Error(`isKotlinWhitespace tests one UTF-16 unit, got <${unit}>`);
  return kotlinWhitespaceWithoutInformationSeparators.test(unit) || (unit >= "\u001C" && unit <= "\u001F");
}

/** Kotlin's `isBlank` on the JVM, which tests each UTF-16 unit with `isWhitespace`. */
export function isKotlinBlank(text: string): boolean {
  for (let index = 0; index < text.length; index++) {
    if (!isKotlinWhitespace(text.charAt(index))) return false;
  }
  return true;
}
