import { useState } from 'react'
import { Anchor, Button, Card, Group, SegmentedControl, Stack, Table, Text, Title } from '@mantine/core'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import type { ExamSession, Page } from '../api/types'
import { PageControls } from '../components/PageControls'
import { StatusBadge } from '../components/StatusBadge'
import { fmtDate, fmtTime } from '../lib/format'

export function SessionsPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? ''
  const [page, setPage] = useState(0)
  const { data: sessionPage, isLoading } = useQuery({
    queryKey: ['sessions', status, page],
    queryFn: () => api<Page<ExamSession>>(`/sessions?page=${page}${status ? `&status=${status}` : ''}`),
  })
  const sessions = sessionPage?.content ?? []

  return (
    <Stack>
      <Group justify="space-between">
        <Title order={2}>Exam Sessions</Title>
        <Button component={Link} to="/pending" variant="light">
          Group pending participants
        </Button>
      </Group>
      <Card withBorder>
        <SegmentedControl
          mb="sm"
          value={status}
          onChange={(v) => {
            setPage(0)
            setParams(v ? { status: v } : {})
          }}
          data={[
            { value: '', label: 'All' },
            { value: 'PLANNED', label: 'Planned' },
            { value: 'NOTIFIED', label: 'Notified' },
            { value: 'RESULTS_RELEASED', label: 'Released' },
          ]}
        />
        <Table.ScrollContainer minWidth={760}>
          <Table striped highlightOnHover>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Date</Table.Th>
                <Table.Th>Course</Table.Th>
                <Table.Th>Venue</Table.Th>
                <Table.Th>Coordinator</Table.Th>
                <Table.Th>Participants</Table.Th>
                <Table.Th>Status</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {sessions.map((s) => (
                <Table.Tr key={s.id}>
                  <Table.Td>
                    <Anchor component={Link} to={`/sessions/${s.id}`} fw={600}>
                      {fmtDate(s.examDate)}
                    </Anchor>
                    <Text size="xs" c="dimmed">
                      {fmtTime(s.startTime)}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <b>{s.courseCode}</b>
                    <Text size="xs" c="dimmed" lineClamp={1}>
                      {s.courseName}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{s.venue}</Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{s.coordinatorName}</Text>
                  </Table.Td>
                  <Table.Td>
                    {s.participantCount}/{s.capacity}
                  </Table.Td>
                  <Table.Td>
                    <StatusBadge status={s.status} />
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
        <PageControls page={sessionPage} onChange={setPage} />
        {!isLoading && sessions.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No exam sessions yet. Group pending participants to create one.
          </Text>
        )}
      </Card>
    </Stack>
  )
}
