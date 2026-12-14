import { expect, type Locator, type Page } from '@playwright/test'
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

  /**
   * Adds `image` turned `degrees` clockwise (whole degrees) and dragged as far as it goes toward the top-left, the
   * crop most likely to show the empty corners around a tilted photo.
   */
  async addTiltedAtEdge(image: TestImage, degrees: number) {
    await this.pickAndCrop('Add photo', image, async (dialog) => {
      const rotation = dialog.getByRole('slider', { name: 'Rotation' })
      for (let step = 0; step < degrees; step++) {
        await rotation.press('ArrowRight')
      }
      await expect(rotation).toHaveAttribute('aria-valuenow', String(degrees))
      const box = (await dialog.getByTestId('container').boundingBox())!
      const centre = { x: box.x + box.width / 2, y: box.y + box.height / 2 }
      await this.page.mouse.move(centre.x, centre.y)
      await this.page.mouse.down()
      await this.page.mouse.move(centre.x + box.width, centre.y + box.height, { steps: 10 })
      await this.page.mouse.up()
    })
  }

  /** Clicks the photo button, picks `image`, adjusts the crop (by default zooms in and tilts a little) and saves it. */
  private async pickAndCrop(buttonName: string, image: TestImage, adjust = PhotoCrop.nudge) {
    const chooser = this.page.waitForEvent('filechooser')
    await this.page.getByRole('button', { name: buttonName }).click()
    await (await chooser).setFiles(image)

    const dialog = this.dialog()
    await expect(dialog).toBeVisible()
    // The picked image must load: a blank cropper here was a real bug.
    await expect
      .poll(() => dialog.locator('img').evaluate((img: HTMLImageElement) => img.complete && img.naturalWidth))
      .toBeGreaterThan(0)
    await adjust(dialog)
    await dialog.getByRole('button', { name: 'Use photo' }).click()
    await expect(dialog).toBeHidden()
  }

  private static async nudge(dialog: Locator) {
    await dialog.getByRole('slider', { name: 'Zoom' }).press('ArrowRight')
    await dialog.getByRole('slider', { name: 'Rotation' }).press('ArrowRight')
  }
}
