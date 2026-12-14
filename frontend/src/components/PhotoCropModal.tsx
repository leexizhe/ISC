import { useState } from 'react'
import { ActionIcon, Box, Button, Group, Modal, Slider, Stack, Text, Tooltip } from '@mantine/core'
import { IconRotate2, IconRotateClockwise2, IconZoomIn } from '@tabler/icons-react'
import Cropper, { type Area } from 'react-easy-crop'
import { cropPassportPhoto, PASSPORT_ASPECT } from '../lib/passportPhoto'
import { notifyError } from '../lib/format'

const MIN_ZOOM = 1
const MAX_ZOOM = 4
const ROTATE_STEP = 90

interface Props {
  /** Object URL of the picked file; mount this modal only while a file is being cropped. */
  src: string
  onClose: () => void
  onCropped: (photo: Blob) => void
}

/** Lets the officer drag and zoom a fixed 35 x 45 mm frame over the picked photo. */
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
          Drag to position the face in the frame; pinch or use the slider to zoom.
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
          <Tooltip label="Rotate left">
            <ActionIcon
              variant="default"
              size="lg"
              onClick={() => setRotation((r) => r - ROTATE_STEP)}
              aria-label="Rotate left"
            >
              <IconRotate2 size={18} />
            </ActionIcon>
          </Tooltip>
          <Tooltip label="Rotate right">
            <ActionIcon
              variant="default"
              size="lg"
              onClick={() => setRotation((r) => r + ROTATE_STEP)}
              aria-label="Rotate right"
            >
              <IconRotateClockwise2 size={18} />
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
