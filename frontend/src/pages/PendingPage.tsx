import { useMemo, useState } from 'react'
import { ActionIcon, Button, Card, Checkbox, Group, Select, Stack, Table, Text, Title, Tooltip } from '@mantine/core'
import { modals } from '@mantine/modals'
import { useMutation, useQuery } from '@tanstack/react-query'
import { IconUsersGroup, IconX } from '@tabler/icons-react'
import { Link, useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import { courseOptions, useCourses } from '../api/queries'
import type { Registration } from '../api/types'
import { GroupSessionDrawer } from '../components/GroupSessionDrawer'
import { ResidencyBadge } from '../components/ResidencyBadge'
import { fmtDateTime, notifyError, notifySuccess } from '../lib/format'

export function PendingPage() {
  const [params, setParams] = useSearchParams()
  const courseId = params.get('courseId')
  const { data: courses } = useCourses()
  const [selected, setSelected] = useState<number[]>([])
  const [drawerOpen, setDrawerOpen] = useState(false)

  const { data: regs = [], isLoading } = useQuery({
    queryKey: ['registrations', 'PENDING', courseId],
    queryFn: () => api<Registration[]>(`/registrations?status=PENDING${courseId ? `&courseId=${courseId}` : ''}`),
  })

  const selectedSet = useMemo(() => new Set(selected), [selected])
  const selectedRegs = useMemo(() => regs.filter((r) => selectedSet.has(r.id)), [regs, selectedSet])
  const selectedCourseIds = new Set(selectedRegs.map((r) => r.courseId))
  const groupCourse = selectedCourseIds.size === 1 ? courses?.find((c) => selectedCourseIds.has(c.id)) : undefined

  const cancel = useMutation({
    mutationFn: (id: number) => api(`/registrations/${id}/cancel`, { method: 'PATCH' }),
    onSuccess: () => notifySuccess('Registration cancelled'),
    onError: notifyError,
  })

  const confirmCancel = (r: Registration) =>
    modals.openConfirmModal({
      title: 'Cancel registration?',
      children: (
        <Text size="sm">
          {r.participantName} will be removed from the pending list for {r.courseCode}.
        </Text>
      ),
      labels: { confirm: 'Cancel registration', cancel: 'Keep' },
      confirmProps: { color: 'red' },
      onConfirm: () => cancel.mutate(r.id),
    })

  const toggle = (id: number) => setSelected((s) => (s.includes(id) ? s.filter((x) => x !== id) : [...s, id]))
  const allSelected = regs.length > 0 && selected.length === regs.length

  return (
    <Stack>
      <Group justify="space-between">
        <Title order={2}>Pending List</Title>
        <Tooltip label="Select participants of one course" disabled={!!groupCourse}>
          <Button
            leftSection={<IconUsersGroup size={18} />}
            disabled={!groupCourse}
            onClick={() => setDrawerOpen(true)}
          >
            Group into exam session
            {selected.length ? ` (${selected.length})` : ''}
          </Button>
        </Tooltip>
      </Group>

      <Card withBorder>
        <Group mb="sm">
          <Select
            placeholder="All courses"
            clearable
            searchable
            w={420}
            maw="100%"
            data={courseOptions(courses, false)}
            value={courseId}
            onChange={(v) => {
              setSelected([])
              setParams(v ? { courseId: v } : {})
            }}
          />
          {selectedCourseIds.size > 1 && (
            <Text size="sm" c="red">
              The selection spans several courses — an exam session is for one course only.
            </Text>
          )}
        </Group>

        <Table.ScrollContainer minWidth={820}>
          <Table striped highlightOnHover>
            <Table.Thead>
              <Table.Tr>
                <Table.Th w={40}>
                  <Checkbox
                    checked={allSelected}
                    indeterminate={selected.length > 0 && !allSelected}
                    onChange={() => setSelected(allSelected ? [] : regs.map((r) => r.id))}
                    aria-label="Select all"
                  />
                </Table.Th>
                <Table.Th>Participant</Table.Th>
                <Table.Th>ID</Table.Th>
                <Table.Th>Course</Table.Th>
                <Table.Th>Attempt</Table.Th>
                <Table.Th>Registered</Table.Th>
                <Table.Th>Remarks</Table.Th>
                <Table.Th />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {regs.map((r) => (
                <Table.Tr key={r.id} bg={selectedSet.has(r.id) ? 'var(--mantine-color-blue-0)' : undefined}>
                  <Table.Td>
                    <Checkbox
                      checked={selectedSet.has(r.id)}
                      onChange={() => toggle(r.id)}
                      aria-label={`Select ${r.participantName}`}
                    />
                  </Table.Td>
                  <Table.Td>
                    <Text component={Link} to={`/participants/${r.participantId}`} fw={600} size="sm">
                      {r.participantName}
                    </Text>
                    <Text size="xs" c="dimmed">
                      {r.company ?? r.email}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{r.idNumber}</Text>
                    <ResidencyBadge residency={r.residency} nationality={r.nationality} />
                  </Table.Td>
                  <Table.Td>
                    <Tooltip label={r.courseName}>
                      <b>{r.courseCode}</b>
                    </Tooltip>
                  </Table.Td>
                  <Table.Td>{r.attemptNo}</Table.Td>
                  <Table.Td>
                    <Text size="sm">{fmtDateTime(r.registeredAt)}</Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="xs" lineClamp={2}>
                      {r.remarks}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Tooltip label="Cancel registration">
                      <ActionIcon
                        variant="subtle"
                        color="red"
                        onClick={() => confirmCancel(r)}
                        aria-label="Cancel registration"
                      >
                        <IconX size={16} />
                      </ActionIcon>
                    </Tooltip>
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
        {!isLoading && regs.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No pending registrations{courseId ? ' for this course' : ''}.
          </Text>
        )}
      </Card>

      <GroupSessionDrawer
        opened={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        course={groupCourse}
        registrationIds={selected}
      />
    </Stack>
  )
}
