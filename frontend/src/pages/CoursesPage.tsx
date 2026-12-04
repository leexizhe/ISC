import { useState } from 'react'
import { ActionIcon, Badge, Card, Group, NumberInput, Stack, Switch, Table, Text, Title, Tooltip } from '@mantine/core'
import { useMutation } from '@tanstack/react-query'
import { IconCheck, IconPencil, IconX } from '@tabler/icons-react'
import { api } from '../api/client'
import { useCourses } from '../api/queries'
import type { Course } from '../api/types'
import { fmtDays, fmtMoney, fmtValidity, notifyError, notifySuccess } from '../lib/format'

export function CoursesPage() {
  const { data: courses = [] } = useCourses()
  const [editing, setEditing] = useState<{ id: number; fee: number } | null>(null)

  const update = useMutation({
    mutationFn: (c: { id: number; feeSgd: number; active: boolean }) =>
      api<Course>(`/courses/${c.id}`, {
        method: 'PUT',
        json: { feeSgd: c.feeSgd, active: c.active },
      }),
    onSuccess: (c) => {
      setEditing(null)
      notifySuccess(`${c.code} updated`)
    },
    onError: notifyError,
  })

  return (
    <Stack>
      <Title order={2}>Courses</Title>
      <Text c="dimmed" size="sm">
        Course catalogue offered at the ISC. Inactive courses are hidden from new registrations.
      </Text>
      <Card withBorder>
        <Table.ScrollContainer minWidth={900}>
          <Table striped>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Code</Table.Th>
                <Table.Th>Course</Table.Th>
                <Table.Th>Type</Table.Th>
                <Table.Th>Duration</Table.Th>
                <Table.Th>Fee</Table.Th>
                <Table.Th>Cert validity</Table.Th>
                <Table.Th>Open</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {courses.map((c) => (
                <Table.Tr key={c.id}>
                  <Table.Td>
                    <b>{c.code}</b>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm">{c.name}</Text>
                    <Text size="xs" c="dimmed">
                      {c.targetAudience}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Badge variant="light" color={c.variant === 'NEW' ? 'navy' : 'cyan'}>
                      {c.variant.toLowerCase()}
                    </Badge>
                  </Table.Td>
                  <Table.Td>{fmtDays(c.durationDays)}</Table.Td>
                  <Table.Td>
                    {editing?.id === c.id ? (
                      <Group gap={4} wrap="nowrap">
                        <NumberInput
                          size="xs"
                          w={110}
                          prefix="S$"
                          decimalScale={2}
                          fixedDecimalScale
                          min={0}
                          value={editing.fee}
                          onChange={(v) => setEditing({ id: c.id, fee: Number(v) || 0 })}
                        />
                        <ActionIcon
                          color="teal"
                          variant="subtle"
                          onClick={() =>
                            update.mutate({
                              id: c.id,
                              feeSgd: editing.fee,
                              active: c.active,
                            })
                          }
                        >
                          <IconCheck size={16} />
                        </ActionIcon>
                        <ActionIcon color="gray" variant="subtle" onClick={() => setEditing(null)}>
                          <IconX size={16} />
                        </ActionIcon>
                      </Group>
                    ) : (
                      <Group gap={4} wrap="nowrap">
                        {fmtMoney(c.feeSgd)}
                        <Tooltip label="Edit fee">
                          <ActionIcon
                            variant="subtle"
                            size="sm"
                            onClick={() => setEditing({ id: c.id, fee: c.feeSgd })}
                          >
                            <IconPencil size={14} />
                          </ActionIcon>
                        </Tooltip>
                      </Group>
                    )}
                  </Table.Td>
                  <Table.Td>{fmtValidity(c.certValidityYears)}</Table.Td>
                  <Table.Td>
                    <Switch
                      checked={c.active}
                      onChange={(e) =>
                        update.mutate({
                          id: c.id,
                          feeSgd: c.feeSgd,
                          active: e.currentTarget.checked,
                        })
                      }
                    />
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
