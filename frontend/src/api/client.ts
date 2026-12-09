/** Every endpoint is versioned under this prefix. */
export const API_BASE = '/api/v1'

export class ApiError extends Error {
  readonly status: number
  /** The errorCode property of the RFC 9457 problem response, e.g. DUPLICATE_OPEN_REGISTRATION. */
  readonly errorCode: string | undefined
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, errorCode?: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.errorCode = errorCode
    this.fieldErrors = fieldErrors
  }
}

/** Spring Security (csrf.spa()) sets this cookie on every response, starting with the initial /auth/me call. */
function csrfToken(): string | undefined {
  const raw = document.cookie
    .split('; ')
    .find((c) => c.startsWith('XSRF-TOKEN='))
    ?.split('=')[1]
  return raw ? decodeURIComponent(raw) : undefined
}

let onUnauthorized: (() => void) | undefined

export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

export async function api<T>(path: string, init: RequestInit & { json?: unknown } = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (init.json !== undefined) headers.set('Content-Type', 'application/json')
  const token = method === 'GET' || method === 'HEAD' ? undefined : csrfToken()
  if (token) headers.set('X-XSRF-TOKEN', token)

  const res = await fetch(API_BASE + path, {
    ...init,
    method,
    headers,
    credentials: 'same-origin',
    body: init.json !== undefined ? JSON.stringify(init.json) : init.body,
  })

  if (res.status === 401) onUnauthorized?.()
  if (!res.ok) {
    let message = `Request failed (${res.status})`
    let errorCode: string | undefined
    let fieldErrors: Record<string, string> = {}
    try {
      const body = await res.json()
      message = body.detail ?? message
      errorCode = body.errorCode
      fieldErrors = body.fieldErrors ?? {}
    } catch {
      // Non-JSON error body; keep the generic message.
    }
    throw new ApiError(res.status, message, errorCode, fieldErrors)
  }
  if (res.status === 204) return undefined as T
  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}
