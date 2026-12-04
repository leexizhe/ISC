import { Badge } from '@mantine/core'
import type { EmailStatus, ExamResult, RegistrationStatus, SessionStatus } from '../api/types'

const COLORS: Record<string, string> = {
  PENDING: 'yellow',
  SCHEDULED: 'blue',
  PASSED: 'teal',
  PASS: 'teal',
  FAILED: 'red',
  FAIL: 'red',
  ABSENT: 'gray',
  CANCELLED: 'gray',
  PLANNED: 'gray',
  NOTIFIED: 'blue',
  RESULTS_RELEASED: 'teal',
  SENT: 'teal',
}

const LABELS: Record<string, string> = {
  RESULTS_RELEASED: 'Results released',
}

export function StatusBadge({ status }: { status: RegistrationStatus | SessionStatus | ExamResult | EmailStatus }) {
  return (
    <Badge color={COLORS[status] ?? 'gray'} variant="light">
      {LABELS[status] ?? status.charAt(0) + status.slice(1).toLowerCase()}
    </Badge>
  )
}
