import { Group, Pagination, Text } from '@mantine/core'
import type { Page } from '../api/types'

/** Pager under a paginated table; hidden when everything fits on one page. */
export function PageControls<T>({ page, onChange }: { page: Page<T> | undefined; onChange: (page: number) => void }) {
  if (!page || page.totalElements <= page.size) return null
  return (
    <Group justify="space-between" mt="sm">
      <Text size="sm" c="dimmed">
        {page.totalElements} total
      </Text>
      <Pagination
        total={Math.ceil(page.totalElements / page.size)}
        value={page.page + 1}
        onChange={(value) => onChange(value - 1)}
      />
    </Group>
  )
}
