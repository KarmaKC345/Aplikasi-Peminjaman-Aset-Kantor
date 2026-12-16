import { z } from 'zod'
import { todayIso } from './dates'

// Skema ini mencerminkan validasi backend (DTO + service), dengan pesan yang sama.
// Backend tetap otoritas akhir; validasi di sini untuk umpan balik cepat.

export const loginSchema = z.object({
  username: z.string().trim().min(1, 'Username wajib diisi').max(50, 'Username maksimal 50 karakter'),
  password: z.string().min(1, 'Password wajib diisi').max(100, 'Password maksimal 100 karakter'),
})

export const assetSchema = z.object({
  code: z
    .string()
    .trim()
    .min(1, 'Kode aset wajib diisi')
    .max(50, 'Kode aset maksimal 50 karakter')
    .regex(/^[A-Za-z0-9-]+$/, 'Kode aset hanya boleh berisi huruf, angka, dan tanda hubung (-)'),
  name: z.string().trim().min(1, 'Nama aset wajib diisi').max(100, 'Nama aset maksimal 100 karakter'),
  category: z.string().trim().min(1, 'Kategori wajib diisi').max(50, 'Kategori maksimal 50 karakter'),
  status: z.enum(['AVAILABLE', 'UNAVAILABLE'], { error: 'Status ketersediaan wajib dipilih' }),
})

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/
const isoDate = (required) => z.string().regex(ISO_DATE, required)
/** Aturan perbandingan hanya berlaku bila tanggalnya terisi; tanggal kosong cukup dilaporkan "wajib diisi". */
const filled = (...dates) => dates.every((d) => ISO_DATE.test(d))

/** `today` bisa diinjeksi agar test deterministik. */
export function makeLoanSchema(today = todayIso()) {
  return z
    .object({
      borrowDate: isoDate('Tanggal pinjam wajib diisi'),
      returnDate: isoDate('Tanggal kembali wajib diisi'),
      purpose: z
        .string()
        .trim()
        .min(5, 'Keperluan harus 5 sampai 255 karakter')
        .max(255, 'Keperluan harus 5 sampai 255 karakter'),
    })
    .refine((v) => !filled(v.borrowDate) || v.borrowDate >= today, {
      path: ['borrowDate'],
      message: 'Tanggal pinjam tidak boleh di masa lalu',
    })
    .refine((v) => !filled(v.borrowDate, v.returnDate) || v.returnDate >= v.borrowDate, {
      path: ['returnDate'],
      message: 'Tanggal kembali tidak boleh lebih awal dari tanggal pinjam',
    })
}

export const rejectSchema = z.object({
  note: z.string().trim().min(1, 'Catatan alasan penolakan wajib diisi').max(255, 'Catatan maksimal 255 karakter'),
})

export const approveSchema = z.object({
  note: z.string().trim().max(255, 'Catatan maksimal 255 karakter'),
})
