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

/** Rounding of subpixel layout. */
const tolerance = 1;

for (const viewportWidth of [1280, 900]) {
  test(`at ${viewportWidth}px a fixedWidth column keeps its width and the relative columns share the rest by their relativeWidth`, async ({
    page,
  }) => {
    await page.setViewportSize({ width: viewportWidth, height: 600 });
    await page.goto(`${url}/iframe.html?id=data-display-table--with-custom-column-widths-story&viewMode=story`);
    await waitForStorybookStoryReady(page);

    const [number, paymentStatus, paymentMethod, totalAmount] = await page
      .getByRole("columnheader")
      .evaluateAll((headers) => headers.map((header) => header.getBoundingClientRect().width));

    expect(totalAmount).toBeCloseTo(150, 0);
    // The automatic table layout hands the rest out close to the `<col>` percentages, not to the pixel.
    expect((number ?? 0) / (paymentStatus ?? 1)).toBeGreaterThan(2 * 0.95);
    expect((number ?? 0) / (paymentStatus ?? 1)).toBeLessThan(2 * 1.05);
    expect(Math.abs((paymentStatus ?? 0) - (paymentMethod ?? 0))).toBeLessThanOrEqual(tolerance);
  });
}
