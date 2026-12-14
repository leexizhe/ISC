import { ABSENT_PARTICIPANT, OPEN_REGISTRATION, RETURNING_PARTICIPANT } from '../demo-data'
import { expect, test } from '../fixtures'
import { newNric, newParticipant } from '../support/testData'

test('registers a new local participant and lists them as pending', async ({ page, registerPage, pendingPage }) => {
  const person = newParticipant()
  await registerPage.goto()

  await registerPage.fillLocal(person)
  await registerPage.chooseCourse('BSC')
  await registerPage.submit()

  await expect(registerPage.successAlert()).toContainText(person.fullName)
  await pendingPage.goto()
  await expect(pendingPage.row(person.fullName)).toContainText('BSC')
  await expect(page.getByText(person.nric)).toBeVisible()
})

test('registers a new foreigner by passport', async ({ registerPage, pendingPage }) => {
  const person = newParticipant()
  await registerPage.goto()

  await registerPage.fillForeigner({
    ...person,
    nationality: 'Indonesia',
    passportExpiry: '2031-06-30',
  })
  await registerPage.chooseCourse('PFSC-REF')
  await registerPage.submit()

  await expect(registerPage.successAlert()).toContainText(person.fullName)
  await pendingPage.goto()
  await expect(pendingPage.row(person.fullName)).toContainText(person.passportNo)
})

test('an NRIC with a wrong check letter is rejected before sending', async ({ page, registerPage }) => {
  const valid = newNric()
  const wrongLetter = valid.slice(0, -1) + (valid.endsWith('A') ? 'B' : 'A')
  await registerPage.goto()
  const requests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'POST' && request.url().includes('/registrations')) requests.push(request.url())
  })

  await registerPage.fillLocal({ ...newParticipant(), nric: wrongLetter })
  await registerPage.chooseCourse('BSC')
  await registerPage.submit()

  await expect(page.getByText('Enter a valid NRIC (e.g. S1234567D)')).toBeVisible()
  expect(requests).toHaveLength(0)
})

test('looking up a returning participant fills in their particulars', async ({ page, registerPage }) => {
  await registerPage.goto()

  await registerPage.lookUp(RETURNING_PARTICIPANT.nric)

  await expect(page.getByText(`Returning participant found: ${RETURNING_PARTICIPANT.fullName}`)).toBeVisible()
  await expect(registerPage.fullName()).toHaveValue(RETURNING_PARTICIPANT.fullName)
  await expect(registerPage.email()).toHaveValue(RETURNING_PARTICIPANT.email)
  await expect(registerPage.company()).toHaveValue(RETURNING_PARTICIPANT.company)
})

test('a second open registration for the same course is refused', async ({ page, registerPage }) => {
  await registerPage.goto()
  await registerPage.lookUp(OPEN_REGISTRATION.nric)
  await expect(registerPage.fullName()).toHaveValue(OPEN_REGISTRATION.fullName)

  await registerPage.chooseCourse(OPEN_REGISTRATION.courseCode)
  await registerPage.submit()

  await expect(
    page.getByText(`This participant already has an open registration for ${OPEN_REGISTRATION.courseCode}`),
  ).toBeVisible()
  await expect(registerPage.successAlert()).toBeHidden()
})

test('re-registers an absent participant from their page', async ({ page, participantPage }) => {
  await participantPage.goto(ABSENT_PARTICIPANT.id)
  const absentRow = participantPage.historyRow(ABSENT_PARTICIPANT.courseCode).filter({ hasText: 'Absent' })

  await absentRow.getByRole('button', { name: 'Re-register' }).click()

  const pendingRow = participantPage.historyRow(ABSENT_PARTICIPANT.courseCode).filter({ hasText: 'Pending' })
  await expect(pendingRow).toBeVisible()
  await expect(pendingRow.getByRole('cell').nth(1)).toHaveText('2')
  await expect(page.getByRole('button', { name: 'Re-register' })).toHaveCount(0)
})
