import { describe, expect, it } from 'vitest'
import { parseApiError } from './client'

describe('parseApiError', () => {
  it('reads the message and field errors from the API envelope', () => {
    const error = { response: { status: 400, data: { success: false, message: 'Input tidak valid', errors: { code: 'x' } } } }
    expect(parseApiError(error)).toEqual({ message: 'Input tidak valid', fieldErrors: { code: 'x' } })
  })

  it('maps the backend cross-field date error onto the returnDate field', () => {
    const error = { response: { data: { message: 'Input tidak valid', errors: { returnDateNotBeforeBorrowDate: 'm' } } } }
    expect(parseApiError(error).fieldErrors).toEqual({ returnDate: 'm' })
  })

  it('explains network failures without leaking internals', () => {
    expect(parseApiError({ message: 'Network Error' }).message).toMatch(/Tidak dapat terhubung/)
    expect(parseApiError({ code: 'ECONNABORTED' }).message).toMatch(/tidak merespons/)
  })
})
