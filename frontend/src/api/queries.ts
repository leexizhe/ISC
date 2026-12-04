import { useMutation, useQuery } from '@tanstack/react-query'
import { api } from './client'
import type { Course, EmailLog, Registration, RegistrationStatus } from './types'
import { notifyError, notifySuccess } from '../lib/format'

// Every successful mutation invalidates all cached queries (see main.tsx), so hooks here need no invalidation lists.

export function useCourses() {
  return useQuery({
    queryKey: ['courses'],
    queryFn: () => api<Course[]>('/courses'),
    staleTime: 60_000,
  })
}

/** Select options grouped by course category, e.g. for Mantine Select `data`. */
export function courseOptions(courses: Course[] | undefined, activeOnly = true) {
  const groups = new Map<string, { value: string; label: string }[]>()
  for (const c of courses ?? []) {
    if (activeOnly && !c.active) continue
    const items = groups.get(c.category) ?? []
    items.push({ value: String(c.id), label: `${c.code} — ${c.name}` })
    groups.set(c.category, items)
  }
  return [...groups.entries()].map(([group, items]) => ({ group, items }))
}

/** Mirrors the backend rule: only failed or absent attempts can be re-registered. */
export const canReregister = (status: RegistrationStatus) => status === 'FAILED' || status === 'ABSENT'

export const isOpen = (status: RegistrationStatus) => status === 'PENDING' || status === 'SCHEDULED'

export function useReregister() {
  return useMutation({
    mutationFn: (registrationId: number) =>
      api<Registration>(`/registrations/${registrationId}/reregister`, {
        method: 'POST',
      }),
    onSuccess: (r) =>
      notifySuccess(`${r.participantName} is pending again for ${r.courseCode} (attempt ${r.attemptNo}).`),
    onError: notifyError,
  })
}

export function useResendEmail() {
  return useMutation({
    mutationFn: (emailId: number) => api<EmailLog>(`/emails/${emailId}/resend`, { method: 'POST' }),
    onSuccess: (e) => {
      if (e.status === 'SENT') notifySuccess(`Email resent to ${e.recipient}`)
      else notifyError(new Error(e.errorMessage ?? 'Resend failed'))
    },
    onError: notifyError,
  })
}
