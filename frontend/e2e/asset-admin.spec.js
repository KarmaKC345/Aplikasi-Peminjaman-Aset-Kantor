import { expect, test } from '@playwright/test'
import { ADMIN, login } from './helpers'

test('admin adds an asset through the category dropdown, then deletes it', async ({ page }) => {
  const code = `E2E-${Date.now().toString(36).toUpperCase()}`

  await login(page, ADMIN)
  await page.getByRole('button', { name: 'Tambah aset' }).click()
  const dialog = page.getByRole('dialog', { name: 'Tambah aset' })
  await dialog.getByLabel('Kode aset').fill(code)
  await dialog.getByLabel('Nama aset').fill('Kamera uji E2E')

  await dialog.getByRole('combobox', { name: 'Kategori' }).click()
  await dialog.getByRole('option', { name: 'Kamera' }).click()
  await expect(dialog.getByRole('combobox', { name: 'Kategori' })).toHaveText('Kamera')
  await dialog.getByRole('button', { name: 'Simpan' }).click()
  await expect(page.getByText('Aset berhasil ditambahkan')).toBeVisible()

  await page.getByRole('searchbox', { name: 'Cari aset' }).fill(code)
  const row = page.getByRole('row').filter({ hasText: code })
  await expect(row).toContainText('Kamera')

  await row.getByRole('button', { name: 'Hapus' }).click()
  await page.getByRole('dialog', { name: 'Hapus aset' }).getByRole('button', { name: 'Hapus' }).click()
  await expect(page.getByText(`Aset ${code} berhasil dihapus`)).toBeVisible()
  // Baris aset hilang; yang tersisa hanya pesan "tidak ada yang cocok" (yang juga memuat kode tersebut).
  await expect(page.getByText(`Tidak ada aset yang cocok dengan "${code}".`)).toBeVisible()
  await expect(row.getByRole('button', { name: 'Hapus' })).toHaveCount(0)
})
