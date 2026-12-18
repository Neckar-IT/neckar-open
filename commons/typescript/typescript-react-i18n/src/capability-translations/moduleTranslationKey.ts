/**
 * The lookup key of the label of a module: `patterns:book-orders` reads `modules.patterns.book-orders`.
 * Each product ships the labels of its own modules under that namespace.
 */
export function moduleTranslationKey(module: string): string {
  return `modules.${module.split(":").join(".")}`;
}
