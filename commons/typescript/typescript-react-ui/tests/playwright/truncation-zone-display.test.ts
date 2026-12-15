/**
 * Imports
 */

import { storybookServerUrl } from "@neckar-hub/playwright-config";
import { waitForStorybookStoryReady } from "@neckar-hub/typescript-react-utils/storybook";
import { expect, test } from "@playwright/test";

/**
 * Configuration
 */

const url = storybookServerUrl(); // the Storybook this run serves — port from the package's Storybook slot

/**
 * jsdom evaluates no stylesheet, so only a browser shows whether the truncation zone or the renderer decides `display`.
 */
test.beforeEach(async ({ page }) => {
  await page.goto(`${url}/iframe.html?id=text-truncatetextcontent--own-display&viewMode=story`);
  await waitForStorybookStoryReady(page);
});

test("a renderer with its own display keeps it in a truncation zone", async ({ page }) => {
  const renderer = page.getByTestId("own-display").locator("[data-text-content]");
  const lines = renderer.locator(":scope > span");

  await expect(renderer).toHaveCSS("display", "grid");
  const nameBox = await lines.nth(0).boundingBox();
  const emailBox = await lines.nth(1).boundingBox();
  expect(nameBox).not.toBeNull();
  expect(emailBox?.y).toBeGreaterThanOrEqual((nameBox?.y ?? 0) + (nameBox?.height ?? 0));
});

test("a renderer without its own display is inline-flex in a truncation zone", async ({ page }) => {
  await expect(page.getByTestId("default-display").locator("[data-text-content]")).toHaveCSS("display", "inline-flex");
});
