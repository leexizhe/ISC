import { useState } from 'react'
import { ActionIcon, Box, Button, Group, Modal, Slider, Stack, Text, Tooltip } from '@mantine/core'
import { IconRotate, IconRotate2, IconZoomIn } from '@tabler/icons-react'
import Cropper, { type Area } from 'react-easy-crop'
import { cropPassportPhoto, PASSPORT_ASPECT } from '../lib/passportPhoto'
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

/** Lets the officer drag, zoom and rotate (any angle) the picked photo under a fixed 35 x 45 mm frame. */
export function PhotoCropModal({ src, onClose, onCropped }: Props) {
  const [crop, setCrop] = useState({ x: 0, y: 0 })
  const [zoom, setZoom] = useState(MIN_ZOOM)
  const [rotation, setRotation] = useState(0)
  const [area, setArea] = useState<Area | null>(null)
  const [saving, setSaving] = useState(false)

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
            crop={crop}
            zoom={zoom}
            rotation={rotation}
            aspect={PASSPORT_ASPECT}
            minZoom={MIN_ZOOM}
            maxZoom={MAX_ZOOM}
            onCropChange={setCrop}
            onZoomChange={setZoom}
            onCropComplete={(_, pixels) => setArea(pixels)}
          />
        </Box>
        <Text size="sm" c="dimmed">
          Drag to position the face in the frame; pinch or use the sliders to zoom and straighten it.
        </Text>
        <Group wrap="nowrap">
          <IconZoomIn size={18} />
          <Slider
            flex={1}
            min={MIN_ZOOM}
            max={MAX_ZOOM}
            step={0.01}
            value={zoom}
            onChange={setZoom}
            label={null}
            thumbLabel="Zoom"
          />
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
