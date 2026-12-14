import { test as base } from '@playwright/test'
import { LoginPage } from './pages/LoginPage'
import { ParticipantPage } from './pages/ParticipantPage'
import { RegisterPage } from './pages/RegisterPage'
import { PendingPage, SessionPage } from './pages/SessionPages'
import { Mailpit } from './support/mailpit'

interface Fixtures {
  loginPage: LoginPage
  registerPage: RegisterPage
  participantPage: ParticipantPage
  pendingPage: PendingPage
  sessionPage: SessionPage
  mailpit: Mailpit
}

/** Specs import `test` and `expect` from here to get the page objects and the Mailpit client. */
export const test = base.extend<Fixtures>({
  loginPage: async ({ page }, use) => use(new LoginPage(page)),
  registerPage: async ({ page }, use) => use(new RegisterPage(page)),
  participantPage: async ({ page }, use) => use(new ParticipantPage(page)),
  pendingPage: async ({ page }, use) => use(new PendingPage(page)),
  sessionPage: async ({ page }, use) => use(new SessionPage(page)),
  mailpit: async ({ request }, use) => use(new Mailpit(request)),
})

export { expect } from '@playwright/test'
