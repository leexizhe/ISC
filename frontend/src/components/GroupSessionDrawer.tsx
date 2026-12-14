import { useState } from 'react'
import {
  Autocomplete,
  Button,
  Drawer,
  Group,
  NumberInput,
  SegmentedControl,
  Select,
  Stack,
  Text,
  TextInput,
} from '@mantine/core'
import { DateInput, TimeInput } from '@mantine/dates'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { api } from '../api/client'
import type { Course, ExamSession, Page, SessionDetail } from '../api/types'
import { fmtDate, fmtTime, notifyError, notifySuccess } from '../lib/format'

const ISC_VENUES = [
  'ISC Full Mission Shiphandling Simulator - Bridge 1',
  'ISC Full Mission Shiphandling Simulator - Bridge 2',
  'ISC Tug Simulator',
  'ISC Part-Task Simulator Room',
  'ISC Classroom 1',
  'ISC Classroom 2',
]

interface Props {
  opened: boolean
  onClose: () => void
  course: Course | undefined
  registrationIds: number[]
}

export function GroupSessionDrawer({ opened, onClose, course, registrationIds }: Props) {
  const navigate = useNavigate()
  const [mode, setMode] = useState<'new' | 'existing'>('new')
  const [examDate, setExamDate] = useState<string | null>(null)
  const [startTime, setStartTime] = useState('09:00')
  const [venue, setVenue] = useState(ISC_VENUES[0])
  const [coordinatorName, setCoordinatorName] = useState('')
  const [coordinatorEmail, setCoordinatorEmail] = useState('')
  const [capacity, setCapacity] = useState<number>(8)
  const [existingId, setExistingId] = useState<string | null>(null)

  // On each open, raise the capacity to fit the selection (state adjusted during render, not in an effect).
  const [wasOpened, setWasOpened] = useState(opened)
  if (opened !== wasOpened) {
    setWasOpened(opened)
    if (opened) setCapacity((c) => Math.max(c, registrationIds.length))
  }

  const { data: openSessions } = useQuery({
    queryKey: ['sessions', 'open', course?.id],
    queryFn: () =>
      api<Page<ExamSession>>(`/sessions?courseId=${course!.id}&openOnly=true&size=200`).then((page) => page.content),
    enabled: opened && !!course,
  })

  const done = (detail: SessionDetail, message: string) => {
    notifySuccess(message)
    onClose()
    navigate(`/sessions/${detail.session.id}`)
  }

  const create = useMutation({
    mutationFn: () =>
      api<SessionDetail>('/sessions', {
        method: 'POST',
        json: {
          courseId: course!.id,
          registrationIds,
          session: {
            examDate,
            startTime,
            venue,
            coordinatorName,
            coordinatorEmail,
            capacity,
          },
        },
      }),
    onSuccess: (d) => done(d, `Exam session created with ${d.registrations.length} participant(s).`),
    onError: notifyError,
  })

  const add = useMutation({
    mutationFn: () =>
      api<SessionDetail>(`/sessions/${existingId}/registrations`, {
        method: 'POST',
        json: { registrationIds },
      }),
    onSuccess: (d) =>
      done(
        d,
        d.session.status === 'NOTIFIED'
          ? `Added and emailed their exam notice. The session now has ${d.registrations.length} participant(s).`
          : `Added to session. It now has ${d.registrations.length} participant(s).`,
      ),
    onError: notifyError,
  })

  const newValid =
    examDate && startTime && venue && coordinatorName.trim() && z.email().safeParse(coordinatorEmail).success

  return (
    <Drawer opened={opened} onClose={onClose} position="right" size="md" title={<b>Group into exam session</b>}>
      <Stack>
        <Text size="sm">
          <b>{registrationIds.length}</b> participant(s) for <b>{course?.code}</b> — {course?.name}
        </Text>
        <SegmentedControl
          value={mode}
          onChange={(v) => setMode(v as 'new' | 'existing')}
          data={[
            { value: 'new', label: 'New session' },
            {
              value: 'existing',
              label: `Existing (${openSessions?.length ?? 0})`,
            },
          ]}
        />
        {mode === 'new' ? (
          <>
            <DateInput
              label="Exam date"
              withAsterisk
              valueFormat="ddd, D MMM YYYY"
              minDate={new Date()}
              value={examDate}
              onChange={setExamDate}
            />
            <TimeInput
              label="Start time"
              withAsterisk
              value={startTime}
              onChange={(e) => setStartTime(e.currentTarget.value)}
            />
            <Autocomplete label="Venue" withAsterisk data={ISC_VENUES} value={venue} onChange={setVenue} />
            <TextInput
              label="Exam coordinator name"
              withAsterisk
              placeholder="e.g. Capt Lim Wei Ming"
              value={coordinatorName}
              onChange={(e) => setCoordinatorName(e.currentTarget.value)}
            />
            <TextInput
              label="Exam coordinator email"
              withAsterisk
              type="email"
              value={coordinatorEmail}
              onChange={(e) => setCoordinatorEmail(e.currentTarget.value)}
            />
            <NumberInput
              label="Capacity"
              min={registrationIds.length || 1}
              max={40}
              value={capacity}
              onChange={(v) => setCapacity(Number(v) || 1)}
            />
            <Group justify="flex-end">
              <Button onClick={() => create.mutate()} loading={create.isPending} disabled={!newValid}>
                Create session
              </Button>
            </Group>
          </>
        ) : (
          <>
            <Select
              label="Session"
              placeholder={openSessions?.length ? 'Pick a session' : 'No open sessions for this course'}
              data={(openSessions ?? []).map((s) => ({
                value: String(s.id),
                label: `${fmtDate(s.examDate)} ${fmtTime(s.startTime)} — ${s.participantCount}/${s.capacity}`,
                disabled: s.participantCount + registrationIds.length > s.capacity,
              }))}
              value={existingId}
              onChange={setExistingId}
            />
            <Text size="xs" c="dimmed">
              Sessions without enough free places are disabled. If the session was already notified, the added
              participants get their exam notice by email and the coordinator gets the updated roster.
            </Text>
            <Group justify="flex-end">
              <Button onClick={() => add.mutate()} loading={add.isPending} disabled={!existingId}>
                Add to session
              </Button>
            </Group>
          </>
        )}
      </Stack>
    </Drawer>
  )
}
