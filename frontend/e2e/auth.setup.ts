import { expect, test as setup } from '@playwright/test'
import { LoginPage } from './pages/LoginPage'

// Logs in once through the UI and saves the session cookie (and XSRF-TOKEN) for every other test.
setup('log in as the counter officer', async ({ page }) => {
  const login = new LoginPage(page)
  await login.goto()
  await login.logIn()
  await expect(page.getByRole('link', { name: 'Pending List' })).toBeVisible()
  await page.context().storageState({ path: 'e2e/.auth/counter.json' })
})
