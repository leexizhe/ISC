import { useState } from 'react'
import { Anchor, Card, Stack, Table, Text, TextInput, Title } from '@mantine/core'
import { useDebouncedValue } from '@mantine/hooks'
import { useQuery } from '@tanstack/react-query'
import { IconSearch } from '@tabler/icons-react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import type { Participant } from '../api/types'
import { ResidencyBadge } from '../components/ResidencyBadge'

export function ParticipantsPage() {
  const [q, setQ] = useState('')
  const [debounced] = useDebouncedValue(q, 300)
  const { data = [], isLoading } = useQuery({
    queryKey: ['participants', debounced],
    queryFn: () => api<Participant[]>(`/participants?q=${encodeURIComponent(debounced)}`),
  })

  return (
    <Stack>
      <Title order={2}>Participants</Title>
      <Card withBorder>
        <TextInput
          mb="sm"
          leftSection={<IconSearch size={16} />}
          placeholder="Search by name, NRIC, passport, FIN or email"
          value={q}
          onChange={(e) => setQ(e.currentTarget.value)}
        />
        <Table.ScrollContainer minWidth={700}>
          <Table striped highlightOnHover>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Name</Table.Th>
                <Table.Th>ID</Table.Th>
                <Table.Th>Residency</Table.Th>
                <Table.Th>Company</Table.Th>
                <Table.Th>Contact</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {data.map((p) => (
                <Table.Tr key={p.id}>
                  <Table.Td>
                    <Anchor component={Link} to={`/participants/${p.id}`} fw={600} size="sm">
                      {p.fullName}
                    </Anchor>
                  </Table.Td>
                  <Table.Td>{p.idNumber}</Table.Td>
                  <Table.Td>
                    <ResidencyBadge size="sm" residency={p.residency} nationality={p.nationality} />
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{p.company}</Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{p.email}</Text>
                    <Text size="xs" c="dimmed">
                      {p.mobile}
                    </Text>
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
        {!isLoading && data.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No participants found.
          </Text>
        )}
      </Card>
    </Stack>
  )
}
