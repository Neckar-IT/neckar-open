import { isKotlinWhitespace } from "./kotlinWhitespace";

const javaScriptWhitespace = /\s/u;

/** Kotlin's `trim()`, plus U+FEFF, which `\s` strips and Kotlin keeps: the form is never stricter than the server. */
export function trimAsKotlin(value: string): string {
  const isStripped = (character: string): boolean => isKotlinWhitespace(character) || javaScriptWhitespace.test(character);
  let start = 0;
  let end = value.length;
  while (start < end && isStripped(value.charAt(start))) {
    start += 1;
  }
  while (end > start && isStripped(value.charAt(end - 1))) {
    end -= 1;
  }
  return value.slice(start, end);
}
