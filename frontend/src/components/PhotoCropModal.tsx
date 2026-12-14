import { useState } from 'react'
import { ActionIcon, Box, Button, Group, Modal, Slider, Stack, Text, Tooltip } from '@mantine/core'
import { IconRotate, IconRotate2, IconZoomIn, IconZoomReset } from '@tabler/icons-react'
import Cropper, { type Area, type Point } from 'react-easy-crop'
import { cropPassportPhoto, PASSPORT_ASPECT } from '../lib/passportPhoto'
import { clampPosition, fitFrame, minZoomFor, type Size } from '../lib/cropBounds'
import { notifyError } from '../lib/format'

const MIN_ZOOM = 1
const MAX_ZOOM = 4
const MAX_ROTATION = 180
const ROTATION_MARKS = [-90, 0, 90].map((value) => ({ value }))

interface Props {
  /** Object URL of the picked file; mount this modal only while a file is being cropped. */
  src: string
  onClose: () => void
  onCropped: (photo: Blob) => void
}

/**
 * Lets the officer drag, zoom and rotate (any angle) the picked photo under a fixed 35 x 45 mm frame. The frame always
 * stays inside the photo: rotating zooms in as far as needed, and dragging stops at the photo's edges.
 */
export function PhotoCropModal({ src, onClose, onCropped }: Props) {
  const [crop, setCrop] = useState<Point>({ x: 0, y: 0 })
  const [zoom, setZoom] = useState(MIN_ZOOM)
  const [rotation, setRotation] = useState(0)
  // The photo's size as shown at zoom 1, unrotated; known once it has loaded (and again on resize).
  const [photo, setPhoto] = useState<Size | null>(null)
  const [area, setArea] = useState<Area | null>(null)
  const [saving, setSaving] = useState(false)

  // `crop` and `zoom` hold what the officer asked for; what is shown is clamped here, during render, so it always uses
  // the current zoom and rotation (react-easy-crop reports a wheel or pinch position before the zoom that goes with it)
  // and the cropper computes the crop area from the clamped position. Rotating back gives the earlier zoom back.
  const frame = photo ? fitFrame(photo, PASSPORT_ASPECT) : undefined
  const minZoom = photo && frame ? minZoomFor(photo, frame, rotation, MIN_ZOOM) : MIN_ZOOM
  const shownZoom = Math.max(zoom, minZoom)
  const shownCrop = photo && frame ? clampPosition(crop, photo, frame, shownZoom, rotation) : crop

  const applyCrop = async () => {
    if (!area) return
    setSaving(true)
    try {
      onCropped(await cropPassportPhoto(src, area, rotation))
    } catch (e) {
      notifyError(e)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal opened onClose={onClose} title="Crop to passport size (35 × 45 mm)" size="lg" centered>
      <Stack>
        <Box pos="relative" h={{ base: 360, sm: 420 }} bg="dark.7" style={{ borderRadius: 8, overflow: 'hidden' }}>
          <Cropper
            image={src}
            crop={shownCrop}
            zoom={shownZoom}
            rotation={rotation}
            aspect={PASSPORT_ASPECT}
            cropSize={frame}
            minZoom={minZoom}
            maxZoom={MAX_ZOOM}
            setMediaSize={({ width, height }) => setPhoto({ width, height })}
            onCropChange={setCrop}
            onZoomChange={setZoom}
            onCropAreaChange={(_, pixels) => setArea(pixels)}
          />
        </Box>
        <Text size="sm" c="dimmed">
          Drag to position the face in the frame; pinch or use the sliders to zoom and straighten it.
        </Text>
        <Group wrap="nowrap">
          <IconZoomIn size={18} />
          <Slider
            flex={1}
            min={minZoom}
            max={MAX_ZOOM}
            step={0.01}
            value={shownZoom}
            onChange={setZoom}
            label={null}
            thumbLabel="Zoom"
          />
          <Tooltip label="Reset zoom">
            <ActionIcon variant="default" size="lg" onClick={() => setZoom(MIN_ZOOM)} aria-label="Reset zoom">
              <IconZoomReset size={18} />
            </ActionIcon>
          </Tooltip>
        </Group>
        <Group wrap="nowrap">
          <IconRotate2 size={18} />
          <Slider
            flex={1}
            min={-MAX_ROTATION}
            max={MAX_ROTATION}
            step={1}
            marks={ROTATION_MARKS}
            value={rotation}
            onChange={setRotation}
            label={(value) => `${value}°`}
            thumbLabel="Rotation"
          />
          <Tooltip label="Reset rotation">
            <ActionIcon variant="default" size="lg" onClick={() => setRotation(0)} aria-label="Reset rotation">
              <IconRotate size={18} />
            </ActionIcon>
          </Tooltip>
        </Group>
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={applyCrop} loading={saving} disabled={!area}>
            Use photo
          </Button>
        </Group>
      </Stack>
    </Modal>
  )
}
