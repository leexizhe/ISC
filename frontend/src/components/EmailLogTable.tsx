import { ActionIcon, Anchor, Badge, Table, Text, Tooltip } from '@mantine/core'
import { IconMailForward } from '@tabler/icons-react'
import { Link } from 'react-router-dom'
import { useResendEmail } from '../api/queries'
import type { EmailLog, EmailType } from '../api/types'
import { fmtDateTime } from '../lib/format'
import { StatusBadge } from './StatusBadge'

const EMAIL_TYPE_LABEL: Record<EmailType, string> = {
  SESSION_PARTICIPANT: 'Exam notice',
  SESSION_COORDINATOR: 'Coordinator roster',
  ECERT: 'E-cert',
  FAIL_REREGISTER: 'Re-register notice',
}

/** Email log rows with a resend action. `showSubject` links each subject to its exam session. */
export function EmailLogTable({ emails, showSubject = false }: { emails: EmailLog[]; showSubject?: boolean }) {
  const resend = useResendEmail()
  return (
    <Table.ScrollContainer minWidth={showSubject ? 900 : 700}>
      <Table striped>
        <Table.Thead>
          <Table.Tr>
            <Table.Th>When</Table.Th>
            <Table.Th>Type</Table.Th>
            <Table.Th>Recipient</Table.Th>
            {showSubject && <Table.Th>Subject</Table.Th>}
            <Table.Th>Status</Table.Th>
            <Table.Th />
          </Table.Tr>
        </Table.Thead>
        <Table.Tbody>
          {emails.map((e) => (
            <Table.Tr key={e.id}>
              <Table.Td>
                <Text size="sm">{fmtDateTime(e.sentAt ?? e.createdAt)}</Text>
              </Table.Td>
              <Table.Td>
                <Badge variant="light" color="gray">
                  {EMAIL_TYPE_LABEL[e.type]}
                </Badge>
              </Table.Td>
              <Table.Td>
                <Text size="sm">{e.recipient}</Text>
              </Table.Td>
              {showSubject && (
                <Table.Td>
                  {e.examSessionId ? (
                    <Anchor component={Link} to={`/sessions/${e.examSessionId}`} size="sm">
                      {e.subject}
                    </Anchor>
                  ) : (
                    <Text size="sm">{e.subject}</Text>
                  )}
                </Table.Td>
              )}
              <Table.Td>
                <StatusBadge status={e.status} />
                {e.errorMessage && (
                  <Text size="xs" c="red" lineClamp={2}>
                    {e.errorMessage}
                  </Text>
                )}
                {e.attempts > 1 && (
                  <Text size="xs" c="dimmed">
                    {e.attempts} attempts
                  </Text>
                )}
              </Table.Td>
              <Table.Td>
                <Tooltip label="Resend">
                  <ActionIcon
                    variant="subtle"
                    onClick={() => resend.mutate(e.id)}
                    aria-label="Resend"
                    loading={resend.isPending && resend.variables === e.id}
                  >
                    <IconMailForward size={16} />
                  </ActionIcon>
                </Tooltip>
              </Table.Td>
            </Table.Tr>
          ))}
        </Table.Tbody>
      </Table>
    </Table.ScrollContainer>
  )
}
