import { useState } from 'react'
import {
  ActionIcon,
  Alert,
  Anchor,
  Button,
  Card,
  Grid,
  Group,
  SegmentedControl,
  Stack,
  Table,
  Text,
  TextInput,
  Title,
  Tooltip,
} from '@mantine/core'
import { modals } from '@mantine/modals'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { IconArrowBackUp, IconCertificate, IconDeviceFloppy, IconSend, IconUserMinus } from '@tabler/icons-react'
import dayjs from 'dayjs'
import { Link, useParams } from 'react-router-dom'
import { api, API_BASE } from '../api/client'
import { useReregister } from '../api/queries'
import type { EmailLog, ExamResult, Page, SessionDetail } from '../api/types'
import { EmailLogTable } from '../components/EmailLogTable'
import { Field } from '../components/Field'
import { ResidencyBadge } from '../components/ResidencyBadge'
import { StatusBadge } from '../components/StatusBadge'
import { fmtDate, fmtDateTime, fmtTime, notifyError, notifySuccess } from '../lib/format'

type Draft = Record<number, { result: ExamResult | null; remarks: string }>

export function SessionDetailPage() {
  const { id } = useParams()
  const queryClient = useQueryClient()
  const [draft, setDraft] = useState<Draft>({})
  // Mail is sent in the background after notify/release, so poll the email log briefly afterwards.
  const [pollUntil, setPollUntil] = useState(0)

  const { data } = useQuery({
    queryKey: ['session', id],
    queryFn: () => api<SessionDetail>(`/sessions/${id}`),
  })
  const { data: emails = [] } = useQuery({
    queryKey: ['emails', 'session', id],
    queryFn: () => api<Page<EmailLog>>(`/emails?examSessionId=${id}&size=200`).then((page) => page.content),
    refetchInterval: () => (Date.now() < pollUntil ? 2_000 : false),
  })

  // Reset the draft whenever fresh session data arrives (state adjusted during render, not in an effect).
  const [draftSource, setDraftSource] = useState<SessionDetail>()
  if (data && data !== draftSource) {
    setDraftSource(data)
    setDraft(
      Object.fromEntries(data.registrations.map((r) => [r.id, { result: r.result, remarks: r.assessorRemarks ?? '' }])),
    )
  }

  // Every other query is invalidated globally after each mutation (see main.tsx).
  const refresh = (d: SessionDetail) => {
    queryClient.setQueryData(['session', id], d)
    setPollUntil(Date.now() + 20_000)
  }

  const putResults = () =>
    api<SessionDetail>(`/sessions/${id}/results`, {
      method: 'PUT',
      json: {
        results: Object.entries(draft).map(([registrationId, v]) => ({
          registrationId: Number(registrationId),
          result: v.result,
          remarks: v.remarks,
        })),
      },
    })

  const notify = useMutation({
    mutationFn: () => api<SessionDetail>(`/sessions/${id}/notify`, { method: 'POST' }),
    onSuccess: (d) => {
      refresh(d)
      notifySuccess(
        `Notification emails are being sent to ${d.registrations.length} participant(s) and the coordinator.`,
      )
    },
    onError: notifyError,
  })

  const saveResults = useMutation({
    mutationFn: putResults,
    onSuccess: (d) => {
      refresh(d)
      notifySuccess('Results saved')
    },
    onError: notifyError,
  })

  const release = useMutation({
    mutationFn: async () => {
      await putResults()
      return api<SessionDetail>(`/sessions/${id}/release`, { method: 'POST' })
    },
    onSuccess: (d) => {
      refresh(d)
      notifySuccess('Results released. E-certs and re-registration emails are being sent.')
    },
    onError: notifyError,
  })

  const remove = useMutation({
    mutationFn: (regId: number) =>
      api<SessionDetail>(`/sessions/${id}/registrations/${regId}`, {
        method: 'DELETE',
      }),
    onSuccess: (d) => {
      refresh(d)
      notifySuccess('Participant moved back to the pending list')
    },
    onError: notifyError,
  })

  const reregister = useReregister()

  if (!data) return null
  const { session: s, registrations: regs } = data
  const released = s.status === 'RESULTS_RELEASED'
  const examDay = !dayjs(s.examDate).isAfter(dayjs(), 'day')
  const passed = regs.filter((r) => r.status === 'PASSED').length
  const tally = { PASS: 0, FAIL: 0, ABSENT: 0 }
  for (const d of Object.values(draft)) if (d.result) tally[d.result]++
  const missing = regs.filter((r) => !draft[r.id]?.result).length

  const setResult = (regId: number, patch: Partial<Draft[number]>) =>
    setDraft((d) => ({ ...d, [regId]: { ...d[regId], ...patch } }))

  const confirmNotify = () =>
    modals.openConfirmModal({
      title: s.status === 'NOTIFIED' ? 'Send notifications again?' : 'Send exam notifications?',
      children: (
        <Text size="sm">
          Each of the {regs.length} participant(s) will receive their exam details, and <b>{s.coordinatorName}</b> (
          {s.coordinatorEmail}) will receive the roster.
        </Text>
      ),
      labels: { confirm: 'Send emails', cancel: 'Cancel' },
      onConfirm: () => notify.mutate(),
    })

  const confirmRelease = () =>
    modals.openConfirmModal({
      title: 'Release results?',
      children: (
        <Stack gap="xs">
          <Text size="sm">
            Passed: <b>{tally.PASS}</b> · Failed: <b>{tally.FAIL}</b> · Absent: <b>{tally.ABSENT}</b>
          </Text>
          <Text size="sm">
            Passed participants will be emailed their e-certificate. Failed and absent participants will be asked to
            come back to register for the next exam. Results cannot be changed afterwards.
          </Text>
        </Stack>
      ),
      labels: { confirm: 'Release results', cancel: 'Cancel' },
      confirmProps: { color: 'teal' },
      onConfirm: () => release.mutate(),
    })

  return (
    <Stack>
      <Group justify="space-between" align="flex-start">
        <div>
          <Anchor component={Link} to="/sessions" size="sm">
            ← Exam sessions
          </Anchor>
          <Title order={2}>
            {s.courseCode} · {fmtDate(s.examDate)}
          </Title>
          <Text c="dimmed">{s.courseName}</Text>
        </div>
        <StatusBadge status={s.status} />
      </Group>

      <Card withBorder>
        <Grid>
          <Field label="Start time">{fmtTime(s.startTime)}</Field>
          <Field label="Venue">{s.venue}</Field>
          <Field label="Coordinator">
            <Text fw={500}>{s.coordinatorName}</Text>
            <Text size="xs">{s.coordinatorEmail}</Text>
          </Field>
          <Field label="Participants">
            <Text fw={500}>
              {regs.length} / {s.capacity}
            </Text>
            {s.notifiedAt && <Text size="xs">Notified {fmtDateTime(s.notifiedAt)}</Text>}
          </Field>
        </Grid>
        {!released && (
          <Group mt="md">
            <Button
              leftSection={<IconSend size={16} />}
              onClick={confirmNotify}
              loading={notify.isPending}
              disabled={!regs.length}
              variant={s.status === 'NOTIFIED' ? 'light' : 'filled'}
            >
              {s.status === 'NOTIFIED' ? 'Resend notifications' : 'Send notifications'}
            </Button>
          </Group>
        )}
      </Card>

      {released && (
        <Alert color="teal" title="Results released">
          {passed} passed (e-certs sent) · {regs.length - passed} failed/absent (asked to re-register) ·{' '}
          {fmtDateTime(s.resultsReleasedAt)}
        </Alert>
      )}

      <Card withBorder>
        <Group justify="space-between" mb="sm">
          <Title order={4}>{released ? 'Results' : 'Roster & results entry'}</Title>
          {!released && (
            <Group>
              <Button
                variant="default"
                leftSection={<IconDeviceFloppy size={16} />}
                onClick={() => saveResults.mutate()}
                loading={saveResults.isPending}
                disabled={!regs.length}
              >
                Save draft
              </Button>
              <Tooltip
                label={!examDay ? 'Results can be released on or after the exam date' : `${missing} result(s) missing`}
                disabled={examDay && missing === 0}
              >
                <Button
                  color="teal"
                  leftSection={<IconCertificate size={16} />}
                  onClick={confirmRelease}
                  loading={release.isPending}
                  disabled={!examDay || missing > 0 || !regs.length}
                >
                  Release results
                </Button>
              </Tooltip>
            </Group>
          )}
        </Group>
        <Table.ScrollContainer minWidth={860}>
          <Table striped>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Participant</Table.Th>
                <Table.Th>ID</Table.Th>
                <Table.Th>Attempt</Table.Th>
                <Table.Th>Result</Table.Th>
                <Table.Th>Assessor remarks</Table.Th>
                <Table.Th />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {regs.map((r) => (
                <Table.Tr key={r.id}>
                  <Table.Td>
                    <Anchor component={Link} to={`/participants/${r.participantId}`} fw={600} size="sm">
                      {r.participantName}
                    </Anchor>
                    <Text size="xs" c="dimmed">
                      {r.email}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{r.idNumber}</Text>
                    <ResidencyBadge residency={r.residency} nationality={r.nationality} />
                  </Table.Td>
                  <Table.Td>{r.attemptNo}</Table.Td>
                  <Table.Td>
                    {released ? (
                      <StatusBadge status={r.status} />
                    ) : (
                      <SegmentedControl
                        size="xs"
                        value={draft[r.id]?.result ?? ''}
                        onChange={(v) =>
                          setResult(r.id, {
                            result: (v || null) as ExamResult | null,
                          })
                        }
                        color={
                          draft[r.id]?.result === 'PASS' ? 'teal' : draft[r.id]?.result === 'FAIL' ? 'red' : 'gray'
                        }
                        data={[
                          { value: 'PASS', label: 'Pass' },
                          { value: 'FAIL', label: 'Fail' },
                          { value: 'ABSENT', label: 'Absent' },
                        ]}
                      />
                    )}
                  </Table.Td>
                  <Table.Td>
                    {released ? (
                      <Text size="sm">{r.assessorRemarks}</Text>
                    ) : (
                      <TextInput
                        size="xs"
                        value={draft[r.id]?.remarks ?? ''}
                        onChange={(e) => setResult(r.id, { remarks: e.currentTarget.value })}
                      />
                    )}
                  </Table.Td>
                  <Table.Td>
                    <Group gap={4} justify="flex-end" wrap="nowrap">
                      {!released && (
                        <Tooltip label="Remove from session (back to pending)">
                          <ActionIcon
                            variant="subtle"
                            color="red"
                            onClick={() => remove.mutate(r.id)}
                            aria-label="Remove from session"
                          >
                            <IconUserMinus size={16} />
                          </ActionIcon>
                        </Tooltip>
                      )}
                      {r.certificateId && (
                        <Button
                          size="compact-xs"
                          variant="light"
                          component="a"
                          href={`${API_BASE}/certificates/${r.certificateId}/pdf`}
                          target="_blank"
                        >
                          {r.certNo}
                        </Button>
                      )}
                      {r.canReregister && (
                        <Button
                          size="compact-xs"
                          variant="light"
                          color="orange"
                          leftSection={<IconArrowBackUp size={14} />}
                          onClick={() => reregister.mutate(r.id)}
                          loading={reregister.isPending && reregister.variables === r.id}
                        >
                          Re-register
                        </Button>
                      )}
                    </Group>
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
        {regs.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No participants in this session.
          </Text>
        )}
      </Card>

      <Card withBorder>
        <Title order={4} mb="sm">
          Emails for this session
        </Title>
        {emails.length ? (
          <EmailLogTable emails={emails} />
        ) : (
          <Text c="dimmed" size="sm">
            No emails sent yet.
          </Text>
        )}
      </Card>
    </Stack>
  )
}
