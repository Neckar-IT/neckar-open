/**
 * Imports
 */

import { storybookServerUrl } from "@neckar-hub/playwright-config";
import { waitForStorybookStoryReady } from "@neckar-hub/typescript-react-utils/storybook";
import { expect, type Page, test } from "@playwright/test";

/**
 * Configuration
 */

const url = storybookServerUrl(); // the Storybook this run serves — port from the package's Storybook slot

/** Rounding of subpixel layout. */
const tolerance = 1;

/**
 * Right edge of a cell's content and right edge of the cell itself, per row.
 */
interface CellLayout {
  contentRight: number;
  cellRight: number;
}

/**
 * Widths jsdom cannot compute: where the content of every cell of a column ends, against the end of its cell.
 */
async function measureColumn(page: Page, storyId: string, columnIndex: number, contentSelector: string): Promise<CellLayout[]> {
  await page.setViewportSize({ width: 1280, height: 600 });
  await page.goto(`${url}/iframe.html?id=${storyId}&viewMode=story`);
  await waitForStorybookStoryReady(page);

  return page.getByTestId("book-table-container").evaluate(
    (container, { columnIndex, contentSelector }) =>
      [...container.querySelectorAll("tbody tr")].map((row) => {
        const cell = row.querySelectorAll("td")[columnIndex];
        const content = cell?.querySelector(contentSelector);
        if (cell === undefined || content === null || content === undefined) {
          throw new Error(`row without content ${contentSelector} in column ${columnIndex}`);
        }
        // A range spans the laid-out text also where an ancestor clips it; `getBoundingClientRect` of the element would too, `clientWidth` would not.
        const text = document.createRange();
        text.selectNodeContents(content);
        return { contentRight: text.getBoundingClientRect().right, cellRight: cell.getBoundingClientRect().right };
      }),
    { columnIndex, contentSelector },
  );
}

const publicationStatusColumn = 4;
const titleColumn = 0;

for (const storyId of ["data-display-table--badge-column-story", "data-display-table--badge-column-with-row-link-story"]) {
  test(`${storyId}: a fitContent column shows every badge in full`, async ({ page }) => {
    const cells = await measureColumn(page, storyId, publicationStatusColumn, "[data-slot=badge]");

    cells.forEach((cell) => expect(cell.contentRight).toBeLessThanOrEqual(cell.cellRight + tolerance));
  });

  test(`${storyId}: a column without fitContent clips its long text at the column boundary`, async ({ page }) => {
    const [longTitle] = await measureColumn(page, storyId, titleColumn, "*");

    expect(longTitle?.contentRight).toBeGreaterThan((longTitle?.cellRight ?? 0) + tolerance);
  });
}
