import { SESSION_FLOW } from '../demo-data'
import { expect, test } from '../fixtures'
import { makePhoto } from '../support/images'
import { singaporeToday } from '../support/testData'

const { courseCode, passes, fails } = SESSION_FLOW
const COORDINATOR = { name: 'Capt E2E Coordinator', email: 'coordinator.e2e@isc.test' }

// The counter's main journey, one step after another on the same session: group → notify → results → release.
test.describe.serial('exam session from pending to released', () => {
  let sessionUrl: string

  test('groups two pending participants into a new session', async ({ page, pendingPage, sessionPage }) => {
    await pendingPage.goto()
    await pendingPage.select(passes.fullName)
    await pendingPage.select(fails.fullName)

    await pendingPage.groupIntoNewSession({
      examDate: singaporeToday(),
      coordinatorName: COORDINATOR.name,
      coordinatorEmail: COORDINATOR.email,
    })

    sessionUrl = page.url()
    await expect(page.getByRole('heading', { name: new RegExp(`^${courseCode} · `) })).toBeVisible()
    await expect(page.getByText('Planned', { exact: true })).toBeVisible()
    await expect(sessionPage.row(passes.fullName)).toBeVisible()
    await expect(sessionPage.row(fails.fullName)).toBeVisible()
  })

  test('sends exam notices to participants and the roster to the coordinator', async ({
    page,
    sessionPage,
    mailpit,
  }) => {
    await page.goto(sessionUrl)

    await sessionPage.sendNotifications()

    await expect(page.getByText('Notified', { exact: true })).toBeVisible()
    await mailpit.waitFor(passes.email, 'Exam Notification')
    await mailpit.waitFor(fails.email, 'Exam Notification')
    await mailpit.waitFor(COORDINATOR.email, `Candidate Roster: ${courseCode}`)
  })

  test('releases results: PASS gets an e-cert with photo, FAIL is invited back', async ({
    page,
    sessionPage,
    participantPage,
    mailpit,
  }) => {
    // The passing participant gets a photo first, so the certificate should print it.
    await participantPage.goto(passes.id)
    await participantPage.photo.add(await makePhoto(page, { width: 1600, height: 1000 }))
    await expect(participantPage.photoImage()).toBeVisible()

    await page.goto(sessionUrl)
    await sessionPage.recordResult(passes.fullName, 'Pass')
    await sessionPage.recordResult(fails.fullName, 'Fail')
    await sessionPage.releaseResults()

    // The page banner, not the toast with the same title.
    await expect(page.getByRole('main').getByRole('alert').filter({ hasText: 'Results released' })).toBeVisible()
    await expect(sessionPage.row(passes.fullName)).toContainText('Passed')
    await expect(sessionPage.row(fails.fullName)).toContainText('Failed')

    // Certificate PDF from the session page: has the cert number and the photo.
    const certLink = sessionPage.row(passes.fullName).getByRole('link', { name: new RegExp(`^ISC-${courseCode}-`) })
    const certNo = (await certLink.textContent())!.trim()
    const pdf = await page.request.get(new URL((await certLink.getAttribute('href'))!, page.url()).href)
    expect(pdf.headers()['content-type']).toBe('application/pdf')
    const pdfText = (await pdf.body()).toString('latin1')
    expect(pdfText.startsWith('%PDF')).toBe(true)
    expect(pdfText).toMatch(/\/Subtype\s*\/Image/)

    // Emails: e-cert with the PDF attached, and the re-register invite.
    const [ecert] = await mailpit.waitFor(passes.email, 'E-Certificate')
    const attachment = await mailpit.firstAttachment(ecert.ID)
    expect(attachment.fileName).toBe(`${certNo}.pdf`)
    expect(attachment.body.toString('latin1')).toMatch(/\/Subtype\s*\/Image/)
    await mailpit.waitFor(fails.email, 'Please Register for the Next Exam')
  })

  test('re-registers the failed participant for the next attempt', async ({ page, sessionPage, pendingPage }) => {
    await page.goto(sessionUrl)

    await sessionPage.row(fails.fullName).getByRole('button', { name: 'Re-register' }).click()

    await expect(
      page.getByText(`${fails.fullName} is pending again for ${courseCode} (attempt ${fails.attemptNo + 1}).`),
    ).toBeVisible()
    // Already pending again, so the session page no longer offers it (a second click would be a duplicate).
    await expect(sessionPage.row(fails.fullName).getByRole('button', { name: 'Re-register' })).toBeHidden()
    await pendingPage.goto()
    const pending = pendingPage.row(fails.fullName)
    await expect(pending).toContainText(courseCode)
    await expect(pending.getByRole('cell').nth(4)).toHaveText(String(fails.attemptNo + 1))
  })
})
