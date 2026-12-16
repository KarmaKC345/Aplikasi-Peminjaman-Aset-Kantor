import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { loanApi } from '../../api/endpoints'
import { ToastProvider } from '../../components/Toast'
import MyLoans from './MyLoans'

vi.mock('../../api/endpoints', () => ({ loanApi: { cancel: vi.fn() } }))

const loan = (id, status, overrides = {}) => ({
  id,
  asset: { id: 1, code: `CAM-00${id}`, name: 'Kamera', category: 'Kamera' },
  borrower: { id: 2, username: 'budi', fullName: 'Budi Santoso' },
  borrowDate: '2026-12-20',
  returnDate: '2026-12-21',
  purpose: 'Dokumentasi',
  status,
  adminNote: null,
  createdAt: '2026-12-16T09:00:00',
  overdue: false,
  ...overrides,
})

function renderLoans(data, onChanged = vi.fn()) {
  render(
    <ToastProvider>
      <MyLoans loans={{ data, loading: false, error: null, reload: vi.fn() }} onChanged={onChanged} />
    </ToastProvider>,
  )
  return onChanged
}

describe('MyLoans', () => {
  afterEach(() => vi.clearAllMocks())

  it('offers cancellation only for requests that are still waiting', () => {
    renderLoans([loan(1, 'PENDING'), loan(2, 'APPROVED'), loan(3, 'REJECTED')])
    expect(screen.getAllByRole('button', { name: 'Batalkan' })).toHaveLength(1)
  })

  it('cancels after confirmation and refreshes the history', async () => {
    loanApi.cancel.mockResolvedValue({ id: 1, status: 'CANCELLED' })
    const onChanged = renderLoans([loan(1, 'PENDING')])

    await userEvent.click(screen.getByRole('button', { name: 'Batalkan' }))
    expect(loanApi.cancel).not.toHaveBeenCalled()
    await userEvent.click(screen.getByRole('button', { name: 'Ya, batalkan' }))

    await waitFor(() => expect(loanApi.cancel).toHaveBeenCalledWith(1))
    expect(onChanged).toHaveBeenCalled()
    expect(await screen.findByText('Pengajuan CAM-001 dibatalkan')).toBeInTheDocument()
  })

  it('warns about overdue loans', () => {
    renderLoans([loan(1, 'APPROVED', { overdue: true })])
    expect(screen.getByText('Terlambat', { selector: '.badge' })).toBeInTheDocument()
    expect(screen.getByText('1 aset sudah lewat tanggal kembali. Segera kembalikan ke admin.')).toBeInTheDocument()
  })

  it('labels cancelled requests', () => {
    renderLoans([loan(1, 'CANCELLED')])
    expect(screen.getByText('Dibatalkan', { selector: '.badge' })).toBeInTheDocument()
  })
})
