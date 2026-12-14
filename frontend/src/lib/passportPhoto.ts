import type { Area } from 'react-easy-crop'
import { api } from '../api/client'
import type { Participant } from '../api/types'

/** Passport photo: 35 x 45 mm. At 300 dpi that is 413 x 531 px, the size the backend stores and prints. */
export const PASSPORT_ASPECT = 35 / 45
const OUTPUT_WIDTH = 413
const OUTPUT_HEIGHT = 531
const JPEG_QUALITY = 0.92

/** The file types the picker offers. iPhones convert HEIC photos to JPEG when a page asks for these. */
export const PHOTO_ACCEPT = 'image/jpeg,image/png'

function loadImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const image = new Image()
    image.onload = () => resolve(image)
    image.onerror = () => reject(new Error('The photo could not be opened. Use a JPEG or PNG image.'))
    image.src = src
  })
}

/**
 * Draws the chosen crop (in the rotated image's pixels, as react-easy-crop reports it) onto a 413 x 531 canvas and
 * returns it as a JPEG. Drawing to a canvas also drops the original file's metadata (EXIF, GPS).
 */
export async function cropPassportPhoto(src: string, crop: Area, rotation: number): Promise<Blob> {
  const image = await loadImage(src)
  const radians = (rotation * Math.PI) / 180
  const sin = Math.abs(Math.sin(radians))
  const cos = Math.abs(Math.cos(radians))
  const rotatedWidth = image.width * cos + image.height * sin
  const rotatedHeight = image.width * sin + image.height * cos

  const output = document.createElement('canvas')
  output.width = OUTPUT_WIDTH
  output.height = OUTPUT_HEIGHT
  const context = output.getContext('2d')!
  context.fillStyle = '#ffffff'
  context.fillRect(0, 0, OUTPUT_WIDTH, OUTPUT_HEIGHT)
  context.imageSmoothingQuality = 'high'
  // One transformed draw straight onto the output: scale the crop to 413 x 531, move its corner to the origin, then
  // rotate about the rotated image's centre. No full-size intermediate canvas (48 MB for a 12 MP phone photo).
  context.scale(OUTPUT_WIDTH / crop.width, OUTPUT_HEIGHT / crop.height)
  context.translate(rotatedWidth / 2 - crop.x, rotatedHeight / 2 - crop.y)
  context.rotate(radians)
  context.drawImage(image, -image.width / 2, -image.height / 2)

  return new Promise((resolve, reject) =>
    output.toBlob(
      (blob) => (blob ? resolve(blob) : reject(new Error('The photo could not be cropped.'))),
      'image/jpeg',
      JPEG_QUALITY,
    ),
  )
}

export function uploadParticipantPhoto(participantId: number, photo: Blob) {
  const form = new FormData()
  form.append('file', photo, 'photo.jpg')
  return api<Participant>(`/participants/${participantId}/photo`, { method: 'POST', body: form })
}
