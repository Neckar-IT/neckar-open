import "@testing-library/jest-dom/vitest";
import i18next from "i18next";
import { initReactI18next } from "react-i18next";
import { beforeEach } from "vitest";

// Initialize i18next with dummy resources so the languages resolve in tests.
beforeEach(async () => {
  await i18next.use(initReactI18next).init({
    resources: {
      en: {
        translation: {
          Cancel: "Cancel",
          Save: "Save",
        },
      },
      de: {
        translation: {
          Cancel: "Abbrechen",
          Save: "Speichern",
        },
      },
    },
    lng: "en",
    interpolation: {
      escapeValue: false,
    },
  });
});
