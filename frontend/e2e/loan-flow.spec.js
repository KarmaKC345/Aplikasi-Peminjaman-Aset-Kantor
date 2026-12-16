import { expect, test } from '@playwright/test'
import { ADMIN, BUDI, fillLoanRequest, futureRange, login, logout, runId } from './helpers'

test('pages are guarded by role', async ({ page }) => {
  await page.goto('/admin')
  await expect(page).toHaveURL(/\/login$/)

  await login(page, BUDI)
  await expect(page).toHaveURL(/\/user$/)
  await page.goto('/admin')
  await expect(page).toHaveURL(/\/user$/)
  await expect(page.getByRole('heading', { name: 'Dashboard admin' })).toHaveCount(0)
})

test('employee requests an asset, admin approves it and marks it returned', async ({ page }) => {
  const purpose = `${runId()} Presentasi klien`
  const dates = futureRange(2)

  await login(page, BUDI)
  const dialog = await fillLoanRequest(page, 'PRJ-001', dates, purpose)
  await dialog.getByRole('button', { name: 'Kirim pengajuan' }).click()
  await expect(page.getByText('Pengajuan terkirim. Admin akan meninjaunya.')).toBeVisible()
  await expect(page.getByRole('row').filter({ hasText: purpose })).toContainText('Menunggu')
  await logout(page)

  await login(page, ADMIN)
  await page.getByRole('searchbox', { name: 'Cari pengajuan' }).fill(purpose)
  const row = page.getByRole('row').filter({ hasText: purpose })
  await expect(row).toHaveCount(1)
  await row.getByRole('button', { name: 'Setujui' }).click()
  const decision = page.getByRole('dialog', { name: 'Setujui pengajuan' })
  await decision.getByLabel('Catatan').fill('Ambil di ruang IT')
  await decision.getByRole('button', { name: 'Setujui' }).click()
  await expect(row).toContainText('Disetujui')
  await expect(row).toContainText('Ambil di ruang IT')

  await row.getByRole('button', { name: 'Tandai dikembalikan' }).click()
  await page.getByRole('button', { name: 'Ya, sudah dikembalikan' }).click()
  await expect(row).toContainText('Dikembalikan')
  await logout(page)

  await login(page, BUDI)
  await expect(page.getByRole('row').filter({ hasText: purpose })).toContainText('Dikembalikan')
})

test('employee cancels a request that is still waiting', async ({ page }) => {
  const purpose = `${runId()} Rapat tim`

  await login(page, BUDI)
  const dialog = await fillLoanRequest(page, 'AUD-001', futureRange(), purpose)
  await dialog.getByRole('button', { name: 'Kirim pengajuan' }).click()
  const row = page.getByRole('row').filter({ hasText: purpose })
  await expect(row).toContainText('Menunggu')

  await row.getByRole('button', { name: 'Batalkan' }).click()
  await page.getByRole('button', { name: 'Ya, batalkan' }).click()

  await expect(row).toContainText('Dibatalkan')
  await expect(row.getByRole('button', { name: 'Batalkan' })).toHaveCount(0)
})

test('clashing dates are flagged before the request is sent', async ({ page }) => {
  const dates = futureRange(3)

  await login(page, BUDI)
  const first = await fillLoanRequest(page, 'LPT-002', dates, `${runId()} Workshop`)
  await first.getByRole('button', { name: 'Kirim pengajuan' }).click()
  await expect(page.getByText('Pengajuan terkirim. Admin akan meninjaunya.')).toBeVisible()

  const second = await fillLoanRequest(page, 'LPT-002', dates, `${runId()} Workshop kedua`)
  await expect(second.getByText(/Bentrok dengan jadwal/)).toBeVisible()
  await second.getByRole('button', { name: 'Kirim pengajuan' }).click()
  await expect(second.getByText(/Pilih tanggal lain/).first()).toBeVisible()
  await expect(second).toBeVisible() // tidak terkirim, pop-up tetap terbuka
})
