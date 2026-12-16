import { fireEvent, render as rtlRender, screen, waitFor } from '@testing-library/react'
import { StrictMode } from 'react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { assetApi, loanApi } from '../../api/endpoints'
import LoanFormModal from './LoanFormModal'

vi.mock('../../api/endpoints', () => ({
  assetApi: { bookings: vi.fn() },
  loanApi: { submit: vi.fn() },
}))
vi.mock('../../lib/dates', async (original) => ({
  ...(await original()),
  todayIso: () => '2026-12-16',
}))

/** Dirender di dalam StrictMode, sama seperti main.jsx. */
const render = (ui) => rtlRender(<StrictMode>{ui}</StrictMode>)

const asset = { id: 7, code: 'LPT-001', name: 'Laptop Dell', category: 'Laptop' }

function setDate(label, value) {
  fireEvent.change(screen.getByLabelText(label, { exact: false }), { target: { value } })
}

describe('LoanFormModal', () => {
  beforeEach(() => {
    assetApi.bookings.mockResolvedValue([{ borrowDate: '2026-12-19', returnDate: '2026-12-23', status: 'PENDING' }])
  })
  afterEach(() => vi.clearAllMocks())

  it('lists the dates that are already taken', async () => {
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={() => {}} />)
    expect(await screen.findByText(/19 Des 2026/)).toBeInTheDocument()
  })

  it('warns about a clash as soon as the chosen dates overlap a booking, and clears it when they do not', async () => {
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={() => {}} />)
    await screen.findByText(/19 Des 2026/)

    setDate('Tanggal Pinjam', '2026-12-20')
    setDate('Tanggal Kembali', '2026-12-22')
    expect(await screen.findByText(/Bentrok dengan jadwal/)).toBeInTheDocument()

    setDate('Tanggal Pinjam', '2026-12-24')
    setDate('Tanggal Kembali', '2026-12-26')
    await waitFor(() => expect(screen.queryByText(/Bentrok dengan jadwal/)).not.toBeInTheDocument())
  })

  it('does not call the API while the dates clash', async () => {
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={() => {}} />)
    await screen.findByText(/19 Des 2026/)
    setDate('Tanggal Pinjam', '2026-12-20')
    setDate('Tanggal Kembali', '2026-12-21')
    await userEvent.type(screen.getByLabelText('Keperluan', { exact: false }), 'Presentasi klien')

    await userEvent.click(screen.getByRole('button', { name: 'Kirim pengajuan' }))

    expect(await screen.findAllByText(/Pilih tanggal lain/)).not.toHaveLength(0)
    expect(loanApi.submit).not.toHaveBeenCalled()
  })

  it('submits a valid, non-clashing request', async () => {
    loanApi.submit.mockResolvedValue({ id: 1 })
    const onSubmitted = vi.fn()
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={onSubmitted} />)
    await screen.findByText(/19 Des 2026/)
    setDate('Tanggal Pinjam', '2026-12-24')
    setDate('Tanggal Kembali', '2026-12-26')
    await userEvent.type(screen.getByLabelText('Keperluan', { exact: false }), 'Workshop tim')

    await userEvent.click(screen.getByRole('button', { name: 'Kirim pengajuan' }))

    await waitFor(() => expect(onSubmitted).toHaveBeenCalled())
    expect(loanApi.submit).toHaveBeenCalledWith({
      assetId: 7, borrowDate: '2026-12-24', returnDate: '2026-12-26', purpose: 'Workshop tim',
    })
  })

  it('shows the server message when the API rejects the request', async () => {
    loanApi.submit.mockRejectedValue({ response: { status: 409, data: { success: false, message: 'Aset sedang tidak tersedia untuk dipinjam' } } })
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={() => {}} />)
    await screen.findByText(/19 Des 2026/)
    await userEvent.type(screen.getByLabelText('Keperluan', { exact: false }), 'Workshop tim')

    await userEvent.click(screen.getByRole('button', { name: 'Kirim pengajuan' }))

    expect(await screen.findByText('Aset sedang tidak tersedia untuk dipinjam')).toBeInTheDocument()
  })

  it('reloads the taken dates after the server reports a clash', async () => {
    // Bergantung pada keadaan, bukan urutan panggilan: StrictMode memanggil effect mount dua kali.
    let someoneElseBooked = false
    assetApi.bookings.mockImplementation(async () =>
      someoneElseBooked ? [{ borrowDate: '2026-12-16', returnDate: '2026-12-17', status: 'PENDING' }] : [],
    )
    loanApi.submit.mockImplementation(async () => {
      someoneElseBooked = true
      throw { response: { status: 409, data: { success: false, message: 'Bentrok' } } }
    })
    render(<LoanFormModal asset={asset} onClose={() => {}} onSubmitted={() => {}} />)
    await screen.findByText(/Belum ada jadwal/)
    await userEvent.type(screen.getByLabelText('Keperluan', { exact: false }), 'Workshop tim')

    await userEvent.click(screen.getByRole('button', { name: 'Kirim pengajuan' }))

    expect(await screen.findByText(/17 Des 2026/)).toBeInTheDocument()
  })
})
