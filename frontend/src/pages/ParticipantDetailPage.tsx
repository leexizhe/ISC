import { Anchor, Button, Card, Flex, Grid, Group, Stack, Table, Text, Title } from '@mantine/core'
import { useQuery } from '@tanstack/react-query'
import { IconArrowBackUp, IconUserPlus } from '@tabler/icons-react'
import { Link, useParams } from 'react-router-dom'
import { api, API_BASE } from '../api/client'
import { useReregister } from '../api/queries'
import type { ParticipantDetail } from '../api/types'
import { Field } from '../components/Field'
import { ParticipantPhoto } from '../components/ParticipantPhoto'
import { StatusBadge } from '../components/StatusBadge'
import { fmtDate, fmtDateTime } from '../lib/format'

export function ParticipantDetailPage() {
  const { id } = useParams()
  const { data } = useQuery({
    queryKey: ['participant', id],
    queryFn: () => api<ParticipantDetail>(`/participants/${id}`),
  })

  const reregister = useReregister()

  if (!data) return null
  const { participant: p, registrations } = data

  return (
    <Stack>
      <Group justify="space-between">
        <div>
          <Anchor component={Link} to="/participants" size="sm">
            ← Participants
          </Anchor>
          <Title order={2}>{p.fullName}</Title>
        </div>
        <Button component={Link} to="/register" variant="light" leftSection={<IconUserPlus size={16} />}>
          New registration
        </Button>
      </Group>

      <Card withBorder>
        <Flex gap="lg" direction={{ base: 'column', sm: 'row' }} align={{ base: 'center', sm: 'flex-start' }}>
          <ParticipantPhoto participantId={p.id} photoUrl={p.photoUrl} />
          <Grid flex={1} w="100%">
            <Field label="Residency">{p.residency === 'LOCAL' ? 'Local' : 'Foreigner'}</Field>
            {p.residency === 'LOCAL' ? (
              <>
                <Field label="NRIC">{p.nric}</Field>
                <Field label="Citizenship">
                  {p.citizenship === 'SINGAPORE_CITIZEN' ? 'Singapore Citizen' : 'Singapore PR'}
                </Field>
              </>
            ) : (
              <>
                <Field label="Passport">{p.passportNo}</Field>
                <Field label="Nationality">{p.nationality}</Field>
                <Field label="Passport expiry">{fmtDate(p.passportExpiry)}</Field>
                <Field label="FIN">{p.fin}</Field>
              </>
            )}
            <Field label="Date of birth">{fmtDate(p.dateOfBirth)}</Field>
            <Field label="Email">{p.email}</Field>
            <Field label="Mobile">{p.mobile}</Field>
            <Field label="Company">{p.company}</Field>
            <Field label="CoC grade">{p.cocGrade}</Field>
            <Field label="CoC number">{p.cocNumber}</Field>
          </Grid>
        </Flex>
      </Card>

      <Card withBorder>
        <Title order={4} mb="sm">
          Registration history
        </Title>
        <Table.ScrollContainer minWidth={760}>
          <Table striped>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Course</Table.Th>
                <Table.Th>Attempt</Table.Th>
                <Table.Th>Registered</Table.Th>
                <Table.Th>Exam date</Table.Th>
                <Table.Th>Status</Table.Th>
                <Table.Th>Certificate</Table.Th>
                <Table.Th />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {registrations.map((r) => (
                <Table.Tr key={r.id}>
                  <Table.Td>
                    <b>{r.courseCode}</b>
                    <Text size="xs" c="dimmed">
                      {r.courseName}
                    </Text>
                  </Table.Td>
                  <Table.Td>{r.attemptNo}</Table.Td>
                  <Table.Td>
                    <Text size="sm">{fmtDateTime(r.registeredAt)}</Text>
                  </Table.Td>
                  <Table.Td>
                    {r.sessionId ? (
                      <Anchor component={Link} to={`/sessions/${r.sessionId}`} size="sm">
                        {fmtDate(r.examDate)}
                      </Anchor>
                    ) : (
                      '—'
                    )}
                  </Table.Td>
                  <Table.Td>
                    <StatusBadge status={r.status} />
                    {r.assessorRemarks && (
                      <Text size="xs" c="dimmed">
                        {r.assessorRemarks}
                      </Text>
                    )}
                  </Table.Td>
                  <Table.Td>
                    {r.certificateId ? (
                      <Anchor href={`${API_BASE}/certificates/${r.certificateId}/pdf`} target="_blank" size="sm">
                        {r.certNo}
                      </Anchor>
                    ) : (
                      '—'
                    )}
                  </Table.Td>
                  <Table.Td>
                    {r.canReregister && (
                      <Button
                        size="compact-xs"
                        variant="light"
                        color="orange"
                        leftSection={<IconArrowBackUp size={14} />}
                        loading={reregister.isPending && reregister.variables === r.id}
                        onClick={() => reregister.mutate(r.id)}
                      >
                        Re-register
                      </Button>
                    )}
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Card>
    </Stack>
  )
}
