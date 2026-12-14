import type { ReactNode } from 'react'
import { Grid, Text } from '@mantine/core'

/** A dimmed label over a value, laid out as a responsive grid cell. */
export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <Grid.Col span={{ base: 6, md: 3 }}>
      <Text size="xs" c="dimmed">
        {label}
      </Text>
      {typeof children === 'string' || children == null ? (
        // Long unbroken values (emails) wrap instead of running into the next column.
        <Text fw={500} style={{ overflowWrap: 'anywhere' }}>
          {children || '—'}
        </Text>
      ) : (
        children
      )}
    </Grid.Col>
  )
}
