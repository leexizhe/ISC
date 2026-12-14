import type { Page } from '@playwright/test'

export interface NewSession {
  examDate: string
  coordinatorName: string
  coordinatorEmail: string
}

/** A table row on the pending list or a session roster, by participant name. */
const participantRow = (page: Page, participantName: string) =>
  page.getByRole('row').filter({ hasText: participantName })

export class PendingPage {
  constructor(private readonly page: Page) {}

  async goto() {
    await this.page.goto('/pending')
  }

  row(participantName: string) {
    return participantRow(this.page, participantName)
  }

  async select(participantName: string) {
    await this.page.getByRole('checkbox', { name: `Select ${participantName}` }).check()
  }

  /** Opens the Group drawer for the selected rows and creates a new session; the app then opens the session page. */
  async groupIntoNewSession(session: NewSession) {
    await this.page.getByRole('button', { name: /^Group into exam session/ }).click()
    const drawer = this.page.getByRole('dialog', { name: 'Group into exam session' })
    const examDate = drawer.getByRole('textbox', { name: 'Exam date' })
    await examDate.fill(session.examDate)
    // Tab, not Escape: Escape would close the drawer.
    await examDate.press('Tab')
    await drawer.getByRole('textbox', { name: 'Exam coordinator name' }).fill(session.coordinatorName)
    await drawer.getByRole('textbox', { name: 'Exam coordinator email' }).fill(session.coordinatorEmail)
    await drawer.getByRole('button', { name: 'Create session' }).click()
    await this.page.waitForURL(/\/sessions\/\d+$/)
  }
}

export class SessionPage {
  constructor(private readonly page: Page) {}

  row(participantName: string) {
    return participantRow(this.page, participantName)
  }

  async sendNotifications() {
    await this.page.getByRole('button', { name: 'Send notifications' }).click()
    await this.page.getByRole('dialog').getByRole('button', { name: 'Send emails' }).click()
  }

  async recordResult(participantName: string, result: 'Pass' | 'Fail' | 'Absent') {
    await this.row(participantName).getByText(result, { exact: true }).click()
  }

  async releaseResults() {
    await this.page.getByRole('button', { name: 'Release results' }).click()
    await this.page.getByRole('dialog').getByRole('button', { name: 'Release results' }).click()
  }
}
