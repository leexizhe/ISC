import type { Page } from '@playwright/test'
import { PhotoCrop } from './PhotoCrop'

export class ParticipantPage {
  readonly photo: PhotoCrop

  constructor(private readonly page: Page) {
    this.photo = new PhotoCrop(page)
  }

  readonly heading = () => this.page.getByRole('heading', { level: 2 })
  readonly photoImage = () => this.page.getByRole('img', { name: 'Participant photo' })
  readonly noPhoto = () => this.page.getByText('No photo', { exact: true })
  readonly historyRows = () => this.page.getByRole('table').getByRole('row')

  async goto(participantId: number) {
    await this.page.goto(`/participants/${participantId}`)
  }

  historyRow(courseCode: string) {
    return this.historyRows().filter({ hasText: courseCode })
  }
}
