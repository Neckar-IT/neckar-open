import i18next, { type i18n, type Resource, type TFunction } from "i18next";
import { createGermanI18n } from "./german-instance/createGermanI18n";

/**
 * Shows the key a component asks for: the first key of a key array, followed by the JSON of the options without
 * `defaultValue`. A call without other options shows the bare key.
 */
export const keyT = ((keys: string | readonly string[], options?: unknown): string => {
  const key = typeof keys === "string" ? keys : (keys[0] ?? "");
  if (typeof options !== "object" || options === null) {
    return key;
  }
  const { defaultValue: _defaultValue, ...shownOptions } = options as Record<string, unknown>;
  return Object.keys(shownOptions).length === 0 ? key : `${key} ${JSON.stringify(shownOptions)}`;
}) as unknown as TFunction<"translation">;

/**
 * What the mocked `useTranslation` returns. Starts in key mode; `useGermanTestTranslation` switches it to German,
 * and the Vitest setup file of an app calls `resetTestTranslation` after every test file.
 */
export const testTranslation: { t: TFunction<"translation">; i18n: i18n } = { t: keyT, i18n: i18next };

export async function useGermanTestTranslation(resources: Resource): Promise<void> {
  const germanI18n = await createGermanI18n(resources);
  testTranslation.i18n = germanI18n;
  testTranslation.t = germanI18n.t as unknown as TFunction<"translation">;
}

export function resetTestTranslation(): void {
  testTranslation.t = keyT;
  testTranslation.i18n = i18next;
}

/**
 * The module `@neckar-hub/typescript-react-i18n` with `useTranslation` returning `testTranslation`, for
 * `vi.mock("@neckar-hub/typescript-react-i18n", async (importOriginal) => withTestTranslation(await importOriginal()))`.
 * `useTranslation` reads `testTranslation` at render time, so a mode set in `beforeAll` applies.
 */
export function withTestTranslation<T extends object>(actual: T): T {
  return { ...actual, useTranslation: () => testTranslation };
}
