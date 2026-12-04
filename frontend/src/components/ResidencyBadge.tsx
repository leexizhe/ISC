import { Badge, type MantineSize } from '@mantine/core'
import type { Residency } from '../api/types'

interface Props {
  residency: Residency
  nationality?: string | null
  size?: MantineSize
}

export function ResidencyBadge({ residency, nationality, size = 'xs' }: Props) {
  return (
    <Badge size={size} variant="outline" color={residency === 'LOCAL' ? 'navy' : 'grape'}>
      {residency === 'LOCAL' ? 'Local' : (nationality ?? 'Foreigner')}
    </Badge>
  )
}
