import { describe, expect, it } from 'vitest'
import { assetSchema, makeLoanSchema, rejectSchema } from './validation'

const TODAY = '2026-12-16'
const loanSchema = makeLoanSchema(TODAY)
const errorsOf = (result) => Object.fromEntries(result.error.issues.map((i) => [i.path.join('.'), i.message]))

describe('loan schema', () => {
  const valid = { borrowDate: TODAY, returnDate: '2026-12-18', purpose: 'Presentasi klien' }

  it('accepts a valid request, including same-day borrow and return', () => {
    expect(loanSchema.safeParse(valid).success).toBe(true)
    expect(loanSchema.safeParse({ ...valid, returnDate: TODAY }).success).toBe(true)
  })

  it('rejects a return date earlier than the borrow date', () => {
    const result = loanSchema.safeParse({ ...valid, borrowDate: '2026-12-20', returnDate: '2026-12-19' })
    expect(errorsOf(result).returnDate).toBe('Tanggal kembali tidak boleh lebih awal dari tanggal pinjam')
  })

  it('rejects a borrow date in the past', () => {
    const result = loanSchema.safeParse({ ...valid, borrowDate: '2026-12-15' })
    expect(errorsOf(result).borrowDate).toBe('Tanggal pinjam tidak boleh di masa lalu')
  })

  it('requires dates and a purpose of 5 to 255 characters', () => {
    const result = loanSchema.safeParse({ borrowDate: '', returnDate: '', purpose: ' abc ' })
    expect(errorsOf(result)).toMatchObject({
      borrowDate: 'Tanggal pinjam wajib diisi',
      returnDate: 'Tanggal kembali wajib diisi',
      purpose: 'Keperluan harus 5 sampai 255 karakter',
    })
    expect(loanSchema.safeParse({ ...valid, purpose: 'x'.repeat(256) }).success).toBe(false)
  })
})

describe('asset schema', () => {
  it('accepts letters, digits and dashes in the code', () => {
    expect(assetSchema.safeParse({ code: 'LPT-001', name: 'Laptop', category: 'Laptop', status: 'AVAILABLE' }).success)
      .toBe(true)
  })

  it('rejects invalid codes, blank fields and unknown statuses', () => {
    const result = assetSchema.safeParse({ code: 'a b!', name: '  ', category: '', status: 'BROKEN' })
    expect(Object.keys(errorsOf(result)).sort()).toEqual(['category', 'code', 'name', 'status'])
  })
})

describe('reject schema', () => {
  it('requires a non-blank note', () => {
    expect(errorsOf(rejectSchema.safeParse({ note: '   ' })).note).toBe('Catatan alasan penolakan wajib diisi')
  })
})
