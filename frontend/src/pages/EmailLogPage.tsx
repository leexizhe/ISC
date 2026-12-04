import { Card, SegmentedControl, Stack, Text, Title } from '@mantine/core'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import type { EmailLog } from '../api/types'
import { EmailLogTable } from '../components/EmailLogTable'

export function EmailLogPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? ''
  const { data = [], isLoading } = useQuery({
    queryKey: ['emails', status],
    queryFn: () => api<EmailLog[]>(`/emails${status ? `?status=${status}` : ''}`),
  })

  return (
    <Stack>
      <Title order={2}>Email Log</Title>
      <Card withBorder>
        <SegmentedControl
          mb="sm"
          value={status}
          onChange={(v) => setParams(v ? { status: v } : {})}
          data={[
            { value: '', label: 'All' },
            { value: 'SENT', label: 'Sent' },
            { value: 'FAILED', label: 'Failed' },
          ]}
        />
        <EmailLogTable emails={data} showSubject />
        {!isLoading && data.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No emails.
          </Text>
        )}
      </Card>
    </Stack>
  )
}
