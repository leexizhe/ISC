import { BOUNCED_EMAIL } from '../demo-data'
import { expect, test } from '../fixtures'

test('resends a bounced email from the Email Log', async ({ page, mailpit }) => {
  await page.goto('/emails?status=FAILED')
  const row = page.getByRole('row').filter({ hasText: BOUNCED_EMAIL.recipient })
  await expect(row).toContainText('Failed')

  await row.getByRole('button', { name: 'Resend' }).click()

  await mailpit.waitFor(BOUNCED_EMAIL.recipient, 'Exam Notification')
  await page.goto('/emails')
  await expect(page.getByRole('row').filter({ hasText: BOUNCED_EMAIL.recipient }).first()).toContainText('Sent')
})
