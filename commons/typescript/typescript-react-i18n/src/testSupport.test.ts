import i18next, { type Resource } from "i18next";
import { afterEach, describe, expect, it } from "vitest";
import {
  keyT,
  resetTestTranslation,
  testTranslation,
  useGermanTestTranslation,
  withTestTranslation,
} from "./testSupport";

afterEach(() => {
  resetTestTranslation();
});

const resources: Resource = {
  de: {
    translation: {
      greeting: "Guten Tag",
      orderOf: "Bestellung von {{name}}",
    },
  },
};

describe("keyT", () => {
  it("returns a single key", () => {
    expect(keyT("books.title")).toBe("books.title");
  });

  it("returns the first key of a key array", () => {
    expect(keyT(["enums.Country.DE", "enums.Country"])).toBe("enums.Country.DE");
  });

  it("appends the options as JSON", () => {
    expect(keyT("bookOrders.archive.activeUsage", { context: "Book", count: 2 })).toBe(
      'bookOrders.archive.activeUsage {"context":"Book","count":2}',
    );
  });

  it("leaves defaultValue out of the JSON", () => {
    expect(keyT("books.title", { defaultValue: "Titel" })).toBe("books.title");
    expect(keyT("books.count", { defaultValue: "Anzahl", count: 3 })).toBe('books.count {"count":3}');
  });
});

describe("testTranslation", () => {
  it("starts in key mode with the i18next singleton", () => {
    expect(testTranslation.t).toBe(keyT);
    expect(testTranslation.i18n).toBe(i18next);
  });

  it("translates to German after useGermanTestTranslation", async () => {
    await useGermanTestTranslation(resources);

    expect(testTranslation.t("orderOf", { name: "<Müller & Söhne>" })).toBe("Bestellung von <Müller & Söhne>");
    expect(testTranslation.i18n.language).toBe("de");
  });

  it("returns to key mode after resetTestTranslation", async () => {
    await useGermanTestTranslation(resources);

    resetTestTranslation();

    expect(testTranslation.t("greeting")).toBe("greeting");
    expect(testTranslation.i18n).toBe(i18next);
  });
});

describe("withTestTranslation", () => {
  it("replaces useTranslation and keeps every other export", () => {
    const formatter = (): string => "formatted";
    const actual = { useTranslation: () => ({ t: () => "real" }), formatter };

    const mocked = withTestTranslation(actual);

    expect(mocked.formatter).toBe(formatter);
    expect(mocked.useTranslation()).toBe(testTranslation);
  });

  it("returns the current mode at call time", async () => {
    const mocked = withTestTranslation({ useTranslation: () => ({ t: keyT }) });

    await useGermanTestTranslation(resources);

    expect(mocked.useTranslation().t("greeting")).toBe("Guten Tag");
  });
});
