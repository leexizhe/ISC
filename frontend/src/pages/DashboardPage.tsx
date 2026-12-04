import { Alert, Anchor, Badge, Card, Group, SimpleGrid, Stack, Table, Text, Title } from '@mantine/core'
import { useQuery } from '@tanstack/react-query'
import { IconAlertTriangle } from '@tabler/icons-react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import type { Dashboard } from '../api/types'
import { StatusBadge } from '../components/StatusBadge'
import { fmtDate, fmtTime } from '../lib/format'

function Stat({ label, value, color, to }: { label: string; value: number; color: string; to: string }) {
  return (
    <Card withBorder component={Link} to={to}>
      <Text size="xs" tt="uppercase" fw={700} c="dimmed">
        {label}
      </Text>
      <Text fz={32} fw={700} c={color}>
        {value}
      </Text>
    </Card>
  )
}

export function DashboardPage() {
  const { data } = useQuery({
    queryKey: ['dashboard'],
    queryFn: () => api<Dashboard>('/dashboard'),
  })

  return (
    <Stack>
      <Title order={2}>Dashboard</Title>
      {data && data.failedEmails > 0 && (
        <Alert color="orange" icon={<IconAlertTriangle />} title="Some emails failed to send">
          {data.failedEmails} email(s) could not be delivered.{' '}
          <Anchor component={Link} to="/emails">
            Review and resend
          </Anchor>
        </Alert>
      )}
      <SimpleGrid cols={{ base: 2, md: 4 }}>
        <Stat label="Pending" value={data?.pending ?? 0} color="yellow.8" to="/pending" />
        <Stat label="Scheduled" value={data?.scheduled ?? 0} color="blue.7" to="/sessions" />
        <Stat label="Passed" value={data?.passed ?? 0} color="teal.7" to="/participants" />
        <Stat label="Failed / absent" value={data?.failed ?? 0} color="red.7" to="/participants" />
      </SimpleGrid>

      <SimpleGrid cols={{ base: 1, lg: 2 }}>
        <Card withBorder>
          <Title order={4} mb="sm">
            Pending by course
          </Title>
          {data?.pendingByCourse.length ? (
            <Table>
              <Table.Tbody>
                {data.pendingByCourse.map((p) => (
                  <Table.Tr key={p.courseId}>
                    <Table.Td>
                      <Anchor component={Link} to={`/pending?courseId=${p.courseId}`}>
                        <b>{p.courseCode}</b>
                      </Anchor>{' '}
                      <Text span size="sm" c="dimmed">
                        {p.courseName}
                      </Text>
                    </Table.Td>
                    <Table.Td ta="right">
                      <Badge color="yellow" variant="light">
                        {p.count}
                      </Badge>
                    </Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          ) : (
            <Text c="dimmed">No one is waiting to be grouped.</Text>
          )}
        </Card>

        <Card withBorder>
          <Title order={4} mb="sm">
            Upcoming exam sessions
          </Title>
          {data?.upcomingSessions.length ? (
            <Table>
              <Table.Tbody>
                {data.upcomingSessions.map((s) => (
                  <Table.Tr key={s.id}>
                    <Table.Td>
                      <Anchor component={Link} to={`/sessions/${s.id}`}>
                        {fmtDate(s.examDate)}
                      </Anchor>
                      <Text size="xs" c="dimmed">
                        {fmtTime(s.startTime)}
                      </Text>
                    </Table.Td>
                    <Table.Td>
                      <b>{s.courseCode}</b>
                    </Table.Td>
                    <Table.Td>
                      {s.participantCount}/{s.capacity}
                    </Table.Td>
                    <Table.Td>
                      <Group justify="flex-end">
                        <StatusBadge status={s.status} />
                      </Group>
                    </Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          ) : (
            <Text c="dimmed">No upcoming sessions.</Text>
          )}
        </Card>
      </SimpleGrid>
    </Stack>
  )
}
