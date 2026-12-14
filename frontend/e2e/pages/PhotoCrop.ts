import { expect, type Page } from '@playwright/test'
import type { TestImage } from '../support/images'

/** Picks a file with a photo button and crops it in the passport crop dialog. */
export class PhotoCrop {
  constructor(private readonly page: Page) {}

  readonly dialog = () => this.page.getByRole('dialog', { name: 'Crop to passport size (35 × 45 mm)' })

  async add(image: TestImage) {
    await this.pickAndCrop('Add photo', image)
  }

  async replace(image: TestImage) {
    await this.pickAndCrop('Replace', image)
  }

  /** Clicks the photo button, picks `image`, zooms in and tilts it a little, and saves the crop. */
  private async pickAndCrop(buttonName: string, image: TestImage) {
    const chooser = this.page.waitForEvent('filechooser')
    await this.page.getByRole('button', { name: buttonName }).click()
    await (await chooser).setFiles(image)

    const dialog = this.dialog()
    await expect(dialog).toBeVisible()
    // The picked image must load: a blank cropper here was a real bug.
    await expect
      .poll(() => dialog.locator('img').evaluate((img: HTMLImageElement) => img.complete && img.naturalWidth))
      .toBeGreaterThan(0)
    await dialog.getByRole('slider', { name: 'Zoom' }).press('ArrowRight')
    await dialog.getByRole('slider', { name: 'Rotation' }).press('ArrowRight')
    await dialog.getByRole('button', { name: 'Use photo' }).click()
    await expect(dialog).toBeHidden()
  }
}
