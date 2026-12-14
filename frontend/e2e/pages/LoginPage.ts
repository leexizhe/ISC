import type { Page } from '@playwright/test'

/** Dev login from backend/src/main/resources/application-local.yml (the e2e backend runs the "local" profile). */
export const COUNTER_LOGIN = { username: 'counter', password: 'isc12345' }

export class LoginPage {
  constructor(private readonly page: Page) {}

  readonly username = () => this.page.getByLabel('Username')
  readonly password = () => this.page.getByRole('textbox', { name: 'Password' })
  readonly submit = () => this.page.getByRole('button', { name: 'Log in' })

  async goto() {
    await this.page.goto('/')
  }

  async logIn(username = COUNTER_LOGIN.username, password = COUNTER_LOGIN.password) {
    await this.username().fill(username)
    await this.password().fill(password)
    await this.submit().click()
  }
}
