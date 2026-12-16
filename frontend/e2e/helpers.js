import { expect } from '@playwright/test'

export const ADMIN = { username: 'admin', password: 'admin123' }
export const BUDI = { username: 'budi', password: 'user123' }

export async function login(page, { username, password }) {
  await page.goto('/login')
  await page.getByLabel('Username').fill(username)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Masuk' }).click()
  await expect(page.getByRole('button', { name: 'Keluar' })).toBeVisible()
}

export async function logout(page) {
  await page.getByRole('button', { name: 'Keluar' }).click()
  await expect(page).toHaveURL(/\/login$/)
}

/** Penanda unik per run, agar data test tidak tertukar dengan data lama di database yang sama. */
export function runId() {
  return `E2E-${Date.now().toString(36)}-${Math.floor(Math.random() * 1e4)}`
}

/** Rentang tanggal acak jauh di masa depan (YYYY-MM-DD), untuk menghindari bentrok dengan run sebelumnya. */
export function futureRange(lengthDays = 1) {
  const start = new Date()
  start.setDate(start.getDate() + 400 + Math.floor(Math.random() * 2000))
  const end = new Date(start)
  end.setDate(end.getDate() + lengthDays)
  const iso = (d) => d.toLocaleDateString('en-CA')
  return { from: iso(start), to: iso(end) }
}

/** Karyawan membuka pop-up pengajuan untuk aset dengan kode tertentu dan mengisinya. */
export async function fillLoanRequest(page, assetCode, { from, to }, purpose) {
  const card = page.getByRole('listitem').filter({ hasText: assetCode })
  await card.getByRole('button', { name: 'Ajukan' }).click()
  const dialog = page.getByRole('dialog', { name: 'Ajukan peminjaman' })
  await dialog.getByLabel('Tanggal pinjam').fill(from)
  await dialog.getByLabel('Tanggal kembali').fill(to)
  await dialog.getByLabel('Keperluan').fill(purpose)
  return dialog
}
