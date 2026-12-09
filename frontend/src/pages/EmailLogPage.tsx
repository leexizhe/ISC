import { useState } from 'react'
import { Card, SegmentedControl, Stack, Text, Title } from '@mantine/core'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import type { EmailLog, Page } from '../api/types'
import { EmailLogTable } from '../components/EmailLogTable'
import { PageControls } from '../components/PageControls'

export function EmailLogPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? ''
  const [page, setPage] = useState(0)
  const { data: emailPage, isLoading } = useQuery({
    queryKey: ['emails', status, page],
    queryFn: () => api<Page<EmailLog>>(`/emails?page=${page}${status ? `&status=${status}` : ''}`),
  })
  const data = emailPage?.content ?? []

  return (
    <Stack>
      <Title order={2}>Email Log</Title>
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
            { value: 'PENDING', label: 'Sending' },
            { value: 'SENT', label: 'Sent' },
            { value: 'FAILED', label: 'Failed' },
          ]}
        />
        <EmailLogTable emails={data} showSubject />
        <PageControls page={emailPage} onChange={setPage} />
        {!isLoading && data.length === 0 && (
          <Text c="dimmed" ta="center" py="lg">
            No emails.
          </Text>
        )}
      </Card>
    </Stack>
  )
}
