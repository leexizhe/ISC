import type { Page } from '@playwright/test'

export interface TestImage {
  name: string
  mimeType: string
  buffer: Buffer
}

/**
 * Draws a simple head-and-shoulders picture in the page's canvas and returns it as a file for `setInputFiles`, so the
 * repo needs no binary fixtures. Landscape sizes make the crop dialog do real work.
 */
export async function makePhoto(
  page: Page,
  { width, height, type = 'image/jpeg' }: { width: number; height: number; type?: 'image/jpeg' | 'image/png' },
): Promise<TestImage> {
  const base64 = await page.evaluate(
    ({ width, height, type }) => {
      const canvas = document.createElement('canvas')
      canvas.width = width
      canvas.height = height
      const g = canvas.getContext('2d')!
      g.fillStyle = '#9db8d9'
      g.fillRect(0, 0, width, height)
      g.fillStyle = '#d9a982'
      g.beginPath()
      g.ellipse(width / 2, height * 0.42, height * 0.18, height * 0.24, 0, 0, Math.PI * 2)
      g.fill()
      g.fillStyle = '#1d3557'
      g.fillRect(width / 2 - height * 0.3, height * 0.7, height * 0.6, height * 0.3)
      return canvas.toDataURL(type, 0.9).split(',')[1]
    },
    { width, height, type },
  )
  const extension = type === 'image/png' ? 'png' : 'jpg'
  return { name: `photo-${width}x${height}.${extension}`, mimeType: type, buffer: Buffer.from(base64, 'base64') }
}

/** Width and height of an image the app serves, decoded by the browser. */
export async function imageSize(page: Page, url: string): Promise<{ width: number; height: number }> {
  return page.evaluate(async (src) => {
    const bitmap = await createImageBitmap(await (await fetch(src)).blob())
    return { width: bitmap.width, height: bitmap.height }
  }, url)
}

/** The colour of the four corner pixels (top-left, top-right, bottom-left, bottom-right) of an image the app serves. */
export async function cornerColours(page: Page, url: string): Promise<[number, number, number][]> {
  return page.evaluate(async (src) => {
    const bitmap = await createImageBitmap(await (await fetch(src)).blob())
    const canvas = new OffscreenCanvas(bitmap.width, bitmap.height)
    const g = canvas.getContext('2d')!
    g.drawImage(bitmap, 0, 0)
    const { width, height } = bitmap
    return [
      [0, 0],
      [width - 1, 0],
      [0, height - 1],
      [width - 1, height - 1],
    ].map(([x, y]) => {
      const [r, gr, b] = g.getImageData(x, y, 1, 1).data
      return [r, gr, b] as [number, number, number]
    })
  }, url)
}
