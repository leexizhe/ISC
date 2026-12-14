import { isValidNric } from '../../src/lib/singaporeId'

const CHECK_LETTERS = 'ABCDEFGHIZJ'
const NAME_WORDS = ['ALPHA', 'BRAVO', 'CHARLIE', 'DELTA', 'ECHO', 'FOXTROT', 'GOLF', 'HOTEL', 'INDIA', 'JULIET']

function randomDigits(count: number) {
  return Array.from({ length: count }, () => Math.floor(Math.random() * 10)).join('')
}

/** A new NRIC that passes the checksum (same rule as the app), for participants created during a test. */
export function newNric(): string {
  for (;;) {
    const digits = randomDigits(7)
    const nric = [...CHECK_LETTERS].map((letter) => `S${digits}${letter}`).find(isValidNric)
    if (nric) return nric
  }
}

/** Particulars for a participant created during a test: unique name and an @isc.test address (Mailpit only). */
export function newParticipant() {
  const suffix = randomDigits(6)
  const word = NAME_WORDS[Math.floor(Math.random() * NAME_WORDS.length)]
  return {
    nric: newNric(),
    passportNo: `E2E${suffix}`,
    fullName: `E2E ${word} ${suffix}`,
    email: `e2e.${suffix}@isc.test`,
    mobile: '+65 9123 4567',
    dateOfBirth: '1990-05-14',
  }
}

/** Today in Singapore as YYYY-MM-DD: the app's business date. */
export function singaporeToday(): string {
  return new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Singapore' })
}
