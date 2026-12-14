// Rows from backend/src/test/resources/db/demo/demo-data.sql that the specs rely on. Each spec uses its own rows, so
// specs never change each other's data, and every scenario can be repeated by hand on a freshly reset dev database.
// Their names start with "<AREA> TEST -" and say what to try. Keep this file in step with demo-data.sql.

/** registration.spec: returning participant, looked up by NRIC; nothing is submitted. */
export const RETURNING_PARTICIPANT = {
  nric: 'S7834521G',
  fullName: 'LOOKUP TEST - RETURNING PARTICIPANT',
  email: 'lookup.test@example.com',
  company: 'Harbour Link Ferries Pte Ltd',
}

/** registration.spec: already has a PENDING registration for BSC, so a second one is refused. */
export const OPEN_REGISTRATION = {
  nric: 'T0156789B',
  fullName: 'DUPLICATE TEST - ALREADY PENDING FOR BSC',
  courseCode: 'BSC',
}

/** registration.spec: ABSENT for PLTM (session 2) and not re-registered yet. */
export const ABSENT_PARTICIPANT = {
  id: 11,
  fullName: 'REREGISTER TEST - ABSENT FOR PLTM',
  courseCode: 'PLTM',
}

/** photo.spec: a participant with no photo. */
export const PHOTO_PARTICIPANT = {
  id: 2,
  fullName: 'PHOTO TEST - NO PHOTO YET',
}

/** session-flow.spec: the two PENDING PFSC registrations, grouped, notified and released. */
export const SESSION_FLOW = {
  courseCode: 'PFSC',
  passes: { id: 10, fullName: 'SESSION TEST - WILL PASS PFSC', email: 'session.pass@example.com' },
  // Second attempt (failed session 1), so re-registering after this FAIL makes attempt 3.
  fails: { id: 8, fullName: 'SESSION TEST - WILL FAIL PFSC', email: 'session.fail@example.com', attemptNo: 2 },
}

/** email-log.spec: the session notice to this address bounced (status FAILED). */
export const BOUNCED_EMAIL = {
  recipient: 'bounced.email@example.com',
}
