import dayjs from 'dayjs'
import { notifications } from '@mantine/notifications'
import { ApiError } from '../api/client'

export const fmtDate = (d: string | null | undefined) => (d ? dayjs(d).format('D MMM YYYY') : '—')
export const fmtDateTime = (d: string | null | undefined) => (d ? dayjs(d).format('D MMM YYYY, h:mm A') : '—')
export const fmtTime = (t: string | null | undefined) => (t ? dayjs(`2000-01-01T${t}`).format('h:mm A') : '—')
export const fmtMoney = (n: number) => `S$${n.toFixed(2)}`
export const fmtDays = (n: number) => (n === 0.5 ? '½ day' : `${n} day${n === 1 ? '' : 's'}`)
export const fmtValidity = (years: number) => (years ? `${years} years` : 'No expiry')

/** Date → ISO date string (YYYY-MM-DD) as the API expects. */
export const toIso = (d: Date | null | undefined) => (d ? dayjs(d).format('YYYY-MM-DD') : undefined)

export function notifyError(err: unknown) {
  notifications.show({
    color: 'red',
    title: 'Something went wrong',
    message: err instanceof ApiError || err instanceof Error ? err.message : String(err),
  })
}

export function notifySuccess(message: string, title = 'Done') {
  notifications.show({ color: 'teal', title, message })
}
