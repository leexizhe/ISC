import { expect, type APIRequestContext } from '@playwright/test'

/** The e2e Mailpit (SMTP 5002); its API is on the web UI port. */
const MAILPIT_API = 'http://localhost:5003/api/v1'

export interface MailSummary {
  ID: string
}

interface MessageDetail {
  Attachments: { PartID: string; FileName: string }[]
}

/** Reads the e2e inbox. Emails are sent after commit on a background thread, so lookups poll until they arrive. */
export class Mailpit {
  constructor(private readonly request: APIRequestContext) {}

  async search(query: string): Promise<MailSummary[]> {
    const response = await this.request.get(`${MAILPIT_API}/search`, { params: { query } })
    expect(response.ok()).toBeTruthy()
    return (await response.json()).messages as MailSummary[]
  }

  /** Waits for an email to `address` whose subject contains `subject`, and returns the matches. */
  async waitFor(address: string, subject: string): Promise<MailSummary[]> {
    const query = `to:"${address}" subject:"${subject}"`
    let messages: MailSummary[] = []
    await expect
      .poll(async () => (messages = await this.search(query)).length, { message: `email to ${address}: ${subject}` })
      .toBeGreaterThan(0)
    return messages
  }

  /** The name and bytes of the first attachment of a message. */
  async firstAttachment(messageId: string): Promise<{ fileName: string; body: Buffer }> {
    const detail = (await (await this.request.get(`${MAILPIT_API}/message/${messageId}`)).json()) as MessageDetail
    const [attachment] = detail.Attachments
    const part = await this.request.get(`${MAILPIT_API}/message/${messageId}/part/${attachment.PartID}`)
    return { fileName: attachment.FileName, body: await part.body() }
  }
}
