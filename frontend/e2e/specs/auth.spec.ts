import { expect, test } from '../fixtures'

// These tests start logged out.
test.use({ storageState: { cookies: [], origins: [] } })

test('wrong password shows an error and stays on the login page', async ({ page, loginPage }) => {
  await loginPage.goto()
  await loginPage.logIn('counter', 'not-the-password')

  await expect(page.getByText(/invalid|incorrect/i)).toBeVisible()
  await expect(loginPage.submit()).toBeVisible()
})

test('logs in to the dashboard and logs out again', async ({ page, loginPage }) => {
  await loginPage.goto()
  await loginPage.logIn()
  await expect(page.getByRole('link', { name: 'Pending List' })).toBeVisible()

  await page.getByRole('button', { name: 'Log out' }).click()

  await expect(loginPage.submit()).toBeVisible()
})

test('a page opened while logged out shows the login page', async ({ page, loginPage }) => {
  await page.goto('/pending')

  await expect(loginPage.submit()).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Pending List' })).toBeHidden()
})
