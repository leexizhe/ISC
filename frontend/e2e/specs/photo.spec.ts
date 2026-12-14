import { PHOTO_PARTICIPANT } from '../demo-data'
import { expect, test } from '../fixtures'
import { imageSize, makePhoto } from '../support/images'
import { newParticipant } from '../support/testData'

// The passport size the backend stores: 35 x 45 mm at 300 dpi.
const PASSPORT_SIZE = { width: 413, height: 531 }

test.describe('participant photo', () => {
  test('adds, replaces and removes a photo on the participant page', async ({ page, participantPage }) => {
    await participantPage.goto(PHOTO_PARTICIPANT.id)
    await expect(participantPage.heading()).toHaveText(PHOTO_PARTICIPANT.fullName)
    await expect(participantPage.noPhoto()).toBeVisible()

    // Add: a landscape photo, cropped to the passport frame.
    const landscape = await makePhoto(page, { width: 1600, height: 1000 })
    await participantPage.photo.add(landscape)
    await expect(participantPage.photoImage()).toBeVisible()
    const firstUrl = await participantPage.photoImage().getAttribute('src')
    expect(await imageSize(page, firstUrl!)).toEqual(PASSPORT_SIZE)

    // Replace: a new version, so a new URL.
    const portrait = await makePhoto(page, { width: 900, height: 1200, type: 'image/png' })
    await participantPage.photo.replace(portrait)
    await expect(participantPage.photoImage()).not.toHaveAttribute('src', firstUrl!)

    // Remove, after confirming.
    await page.getByRole('button', { name: 'Remove' }).click()
    await page.getByRole('dialog', { name: 'Remove photo?' }).getByRole('button', { name: 'Remove' }).click()
    await expect(participantPage.noPhoto()).toBeVisible()
  })

  test('saves the photo picked while registering', async ({ page, registerPage, participantPage }) => {
    const person = newParticipant()
    await registerPage.goto()
    await registerPage.fillLocal(person)
    await registerPage.photo.add(await makePhoto(page, { width: 1200, height: 900 }))
    await expect(page.getByRole('img', { name: 'Participant photo' })).toBeVisible()
    await registerPage.chooseCourse('BSC')

    await registerPage.submit()

    await expect(registerPage.successAlert()).toContainText(person.fullName)
    await page.getByRole('link', { name: 'Participants' }).click()
    await page.getByPlaceholder('Search by name, NRIC, passport, FIN or email').fill(person.nric)
    await page.getByRole('link', { name: person.fullName }).click()
    await expect(participantPage.photoImage()).toBeVisible()
    const url = await participantPage.photoImage().getAttribute('src')
    expect(await imageSize(page, url!)).toEqual(PASSPORT_SIZE)
  })
})
