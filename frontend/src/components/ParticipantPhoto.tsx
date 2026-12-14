import { useRef, useState } from 'react'
import { Box, Button, Center, FileButton, Group, Image, Stack, Text } from '@mantine/core'
import { modals } from '@mantine/modals'
import { useMutation } from '@tanstack/react-query'
import { IconCamera, IconTrash, IconUser } from '@tabler/icons-react'
import { api } from '../api/client'
import { notifyError, notifySuccess } from '../lib/format'
import { PHOTO_ACCEPT, uploadParticipantPhoto } from '../lib/passportPhoto'
import { PhotoCropModal } from './PhotoCropModal'

// 35 x 45 mm shown at 4 px per mm.
const FRAME_WIDTH = 140
const FRAME_HEIGHT = 180

/** A passport-proportioned photo, or a placeholder silhouette when there is none. */
function PhotoFrame({ src }: { src: string | null }) {
  return (
    <Box
      w={FRAME_WIDTH}
      h={FRAME_HEIGHT}
      bg="gray.1"
      style={{ border: '1px solid var(--mantine-color-gray-4)', borderRadius: 4, overflow: 'hidden', flexShrink: 0 }}
    >
      {src ? (
        <Image src={src} alt="Participant photo" w={FRAME_WIDTH} h={FRAME_HEIGHT} fit="cover" />
      ) : (
        <Center h="100%">
          <Stack gap={4} align="center">
            <IconUser size={48} color="var(--mantine-color-gray-5)" />
            <Text size="xs" c="dimmed">
              No photo
            </Text>
          </Stack>
        </Center>
      )}
    </Box>
  )
}

/**
 * Picks a file and opens the crop dialog; hands back the cropped 35 x 45 mm JPEG. Object URLs here are made and
 * revoked in event handlers, not in effects: StrictMode runs effect cleanups an extra time and would revoke them early.
 */
function PickAndCrop({ label, onCropped }: { label: string; onCropped: (photo: Blob) => void }) {
  const [src, setSrc] = useState<string | null>(null)
  const resetRef = useRef<() => void>(null)

  const pick = (file: File | null) => {
    if (file) setSrc(URL.createObjectURL(file))
  }
  const close = () => {
    if (src) URL.revokeObjectURL(src)
    setSrc(null)
    resetRef.current?.()
  }

  return (
    <>
      <FileButton onChange={pick} accept={PHOTO_ACCEPT} resetRef={resetRef}>
        {(props) => (
          <Button {...props} size="xs" variant="light" leftSection={<IconCamera size={14} />}>
            {label}
          </Button>
        )}
      </FileButton>
      {src && (
        <PhotoCropModal
          src={src}
          onClose={close}
          onCropped={(photo) => {
            close()
            onCropped(photo)
          }}
        />
      )}
    </>
  )
}

/** Photo card on the participant page: upload, replace or remove the saved photo. */
export function ParticipantPhoto({ participantId, photoUrl }: { participantId: number; photoUrl: string | null }) {
  const upload = useMutation({
    mutationFn: (photo: Blob) => uploadParticipantPhoto(participantId, photo),
    onSuccess: () => notifySuccess('The photo will appear on new and downloaded e-certificates.', 'Photo saved'),
    onError: notifyError,
  })
  const remove = useMutation({
    mutationFn: () => api<void>(`/participants/${participantId}/photo`, { method: 'DELETE' }),
    onSuccess: () => notifySuccess('Photo removed'),
    onError: notifyError,
  })

  const confirmRemove = () =>
    modals.openConfirmModal({
      title: 'Remove photo?',
      children: <Text size="sm">E-certificates downloaded from now on will have no photo.</Text>,
      labels: { confirm: 'Remove', cancel: 'Cancel' },
      confirmProps: { color: 'red' },
      onConfirm: () => remove.mutate(),
    })

  return (
    <Stack gap="xs" align="center">
      <PhotoFrame src={photoUrl} />
      <Group gap="xs">
        <PickAndCrop label={photoUrl ? 'Replace' : 'Add photo'} onCropped={(photo) => upload.mutate(photo)} />
        {photoUrl && (
          <Button
            size="xs"
            variant="subtle"
            color="red"
            leftSection={<IconTrash size={14} />}
            loading={remove.isPending}
            onClick={confirmRemove}
          >
            Remove
          </Button>
        )}
      </Group>
      {upload.isPending && (
        <Text size="xs" c="dimmed">
          Uploading…
        </Text>
      )}
    </Stack>
  )
}

/** A cropped photo not yet uploaded, with an object URL for its preview. Revoke the URL when dropping it. */
export interface CroppedPhoto {
  blob: Blob
  url: string
}

/**
 * Photo field for the registration form: holds the cropped photo until the registration is saved, then the page
 * uploads it. Shows the returning participant's saved photo when no new one is picked.
 */
export function PhotoPicker({
  value,
  onChange,
  savedUrl,
}: {
  value: CroppedPhoto | null
  onChange: (photo: CroppedPhoto | null) => void
  savedUrl: string | null
}) {
  const replace = (blob: Blob | null) => {
    if (value) URL.revokeObjectURL(value.url)
    onChange(blob ? { blob, url: URL.createObjectURL(blob) } : null)
  }

  return (
    <Group align="flex-end">
      <PhotoFrame src={value?.url ?? savedUrl} />
      <Stack gap="xs">
        <Text size="sm" c="dimmed">
          Optional. Printed on the e-certificate.
        </Text>
        <Group gap="xs">
          <PickAndCrop label={value || savedUrl ? 'Replace photo' : 'Add photo'} onCropped={replace} />
          {value && (
            <Button size="xs" variant="subtle" color="gray" onClick={() => replace(null)}>
              Discard new photo
            </Button>
          )}
        </Group>
      </Stack>
    </Group>
  )
}
