/*
 * Keeps the passport frame inside a rotated photo, so a crop never shows the empty corners around a tilted image.
 *
 * react-easy-crop draws the photo as `translate(x, y) rotate(rotation) scale(zoom)` about the centre of the frame. In
 * the photo's own (rotated) axes the frame becomes a box of half-extents `ex`, `ey`, and the photo a box of half-size
 * `zoom * W / 2`, `zoom * H / 2`. The frame fits when its box fits in the photo's: that gives the smallest zoom, and,
 * at a given zoom, an axis-aligned range for the position in those axes.
 */

/** A width and height in screen pixels. */
export interface Size {
  width: number
  height: number
}

export interface Point {
  x: number
  y: number
}

/** The largest frame of `aspect` that fits in the photo as shown at zoom 1, unrotated. */
export function fitFrame(photo: Size, aspect: number): Size {
  return photo.width > photo.height * aspect
    ? { width: photo.height * aspect, height: photo.height }
    : { width: photo.width, height: photo.width / aspect }
}

function frameHalfExtents(frame: Size, rotation: number) {
  const radians = (rotation * Math.PI) / 180
  const sin = Math.abs(Math.sin(radians))
  const cos = Math.abs(Math.cos(radians))
  return {
    x: (frame.width * cos + frame.height * sin) / 2,
    y: (frame.width * sin + frame.height * cos) / 2,
  }
}

/** The smallest zoom at which the frame fits inside the photo rotated by `rotation` degrees. */
export function minZoomFor(photo: Size, frame: Size, rotation: number, floor: number): number {
  const half = frameHalfExtents(frame, rotation)
  return Math.max(floor, (2 * half.x) / photo.width, (2 * half.y) / photo.height)
}

/** The position nearest to `position` at which the frame stays inside the photo. */
export function clampPosition(position: Point, photo: Size, frame: Size, zoom: number, rotation: number): Point {
  const radians = (rotation * Math.PI) / 180
  const sin = Math.sin(radians)
  const cos = Math.cos(radians)
  const half = frameHalfExtents(frame, rotation)
  const maxX = Math.max(0, (zoom * photo.width) / 2 - half.x)
  const maxY = Math.max(0, (zoom * photo.height) / 2 - half.y)
  // Into the photo's axes (rotate by -rotation), clamp, and back (rotate by +rotation).
  const u = Math.min(maxX, Math.max(-maxX, cos * position.x + sin * position.y))
  const v = Math.min(maxY, Math.max(-maxY, -sin * position.x + cos * position.y))
  return { x: cos * u - sin * v, y: sin * u + cos * v }
}
