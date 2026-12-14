import { expect, type Page } from '@playwright/test'
import { PhotoCrop } from './PhotoCrop'

export interface LocalParticulars {
  nric: string
  fullName: string
  dateOfBirth: string
  email: string
  mobile: string
}

export interface ForeignParticulars extends Omit<LocalParticulars, 'nric'> {
  passportNo: string
  nationality: string
  passportExpiry: string
}

export class RegisterPage {
  readonly photo: PhotoCrop

  constructor(private readonly page: Page) {
    this.photo = new PhotoCrop(page)
  }

  readonly lookupInput = () => this.page.getByPlaceholder('e.g. S1234567D or E1234567')
  readonly nric = () => this.page.getByRole('textbox', { name: 'NRIC', exact: true })
  readonly fullName = () => this.page.getByRole('textbox', { name: 'Full name (as in ID)' })
  readonly email = () => this.page.getByRole('textbox', { name: 'Email', exact: true })
  readonly company = () => this.page.getByRole('textbox', { name: 'Company / employer' })
  readonly submitButton = () => this.page.getByRole('button', { name: 'Register', exact: true })
  readonly successAlert = () =>
    this.page.getByRole('main').getByRole('alert').filter({ hasText: 'Registration recorded' })

  async goto() {
    await this.page.goto('/register')
  }

  async lookUp(idNumber: string) {
    await this.lookupInput().fill(idNumber)
    await this.page.getByRole('button', { name: 'Look up' }).click()
  }

  async fillLocal(p: LocalParticulars) {
    await this.page
      .locator('label')
      .filter({ hasText: /^Local \(Citizen \/ PR\)$/ })
      .click()
    await this.nric().fill(p.nric)
    await this.pickOption('Citizenship', 'Singapore Citizen')
    await this.fillParticulars(p)
  }

  async fillForeigner(p: ForeignParticulars) {
    await this.page
      .locator('label')
      .filter({ hasText: /^Foreigner$/ })
      .click()
    await this.page.getByRole('textbox', { name: 'Passport number' }).fill(p.passportNo)
    await this.page.getByRole('combobox', { name: 'Nationality' }).fill(p.nationality)
    await this.page.getByRole('option', { name: p.nationality, exact: true }).click()
    await this.fillDate('Passport expiry', p.passportExpiry)
    await this.fillParticulars(p)
  }

  /** Types the course code into the searchable select and picks the first match with the keyboard, which also works
   *  on a phone, where the dropdown can open below the visible screen. */
  async chooseCourse(courseCode: string) {
    const course = this.page.getByRole('combobox', { name: 'Course', exact: true })
    await course.click()
    await course.fill(courseCode)
    await course.press('ArrowDown')
    await course.press('Enter')
    await expect(course).toHaveValue(new RegExp(`^${courseCode} — `))
  }

  async submit() {
    await this.submitButton().click()
  }

  private async fillParticulars(p: Omit<LocalParticulars, 'nric'>) {
    await this.fullName().fill(p.fullName)
    await this.fillDate('Date of birth', p.dateOfBirth)
    await this.email().fill(p.email)
    await this.page.getByRole('textbox', { name: 'Mobile' }).fill(p.mobile)
  }

  private async pickOption(label: string, option: string) {
    await this.page.getByRole('combobox', { name: label, exact: true }).click()
    await this.page.getByRole('option', { name: option, exact: true }).click()
  }

  /** Mantine DateInput parses a typed YYYY-MM-DD when it loses focus. */
  private async fillDate(label: string, isoDate: string) {
    const input = this.page.getByRole('textbox', { name: label, exact: true })
    await input.fill(isoDate)
    await input.press('Tab')
  }
}
