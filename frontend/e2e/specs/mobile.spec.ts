import { expect, test } from '../fixtures'
import { makePhoto } from '../support/images'
import { newParticipant } from '../support/testData'

// Runs in the "mobile" project (phone viewport, touch): the counter officer on a phone.

test('registers with a photo taken on the phone', async ({ page, registerPage }) => {
  const person = newParticipant()
  await page.goto('/')
  await page.getByRole('button', { name: 'Toggle navigation' }).click()
  await page.getByRole('link', { name: 'New Registration' }).click()

  await registerPage.fillLocal(person)
  await registerPage.photo.add(await makePhoto(page, { width: 1000, height: 1600 }))
  await registerPage.chooseCourse('BSC')
  await registerPage.submit()

  await expect(registerPage.successAlert()).toContainText(person.fullName)
})

test('participant page fits the phone screen with the photo above the particulars', async ({
  page,
  participantPage,
}) => {
  await participantPage.goto(1)

  const frame = participantPage.noPhoto().or(participantPage.photoImage())
  const residency = page.getByText('Residency', { exact: true })
  const frameBox = (await frame.first().boundingBox())!
  const residencyBox = (await residency.boundingBox())!
  expect(frameBox.y + frameBox.height).toBeLessThan(residencyBox.y)
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true)
})
