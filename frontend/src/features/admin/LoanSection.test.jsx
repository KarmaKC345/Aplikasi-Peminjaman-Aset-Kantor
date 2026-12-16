import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { loanApi } from '../../api/endpoints'
import { ToastProvider } from '../../components/Toast'
import LoanSection from './LoanSection'

vi.mock('../../api/endpoints', () => ({
  loanApi: { search: vi.fn(), summary: vi.fn(), markReturned: vi.fn() },
}))

const loan = (id, overrides = {}) => ({
  id,
  asset: { id: 1, code: `LPT-00${id}`, name: 'Laptop', category: 'Laptop' },
  borrower: { id: 2, username: 'budi', fullName: 'Budi Santoso' },
  borrowDate: '2026-12-10',
  returnDate: '2026-12-12',
  purpose: 'Presentasi',
  status: 'APPROVED',
  statusLabel: 'Disetujui',
  adminNote: null,
  decidedBy: 'Administrator',
  createdAt: '2026-12-09T09:00:00',
  overdue: false,
  ...overrides,
})

const page = (items, { page: p = 0, totalItems = items.length, totalPages = 1 } = {}) => ({
  items, page: p, size: 10, totalItems, totalPages,
})

function renderSection() {
  render(
    <ToastProvider>
      <LoanSection version={0} onChanged={() => {}} />
    </ToastProvider>,
  )
}

describe('LoanSection', () => {
  beforeEach(() => {
    loanApi.summary.mockResolvedValue({ all: 12, pending: 2, approved: 3, rejected: 1, returned: 5, cancelled: 1, overdue: 1 })
    loanApi.search.mockResolvedValue(page([loan(1, { overdue: true }), loan(2)], { totalItems: 12, totalPages: 2 }))
  })
  afterEach(() => {
    vi.clearAllMocks()
    vi.useRealTimers()
  })

  it('shows the counts per filter and flags overdue loans', async () => {
    renderSection()

    expect(await screen.findByText('2 menunggu keputusan, 1 terlambat dikembalikan')).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: /^Terlambat\s*1$/ })).toBeInTheDocument()
    expect(screen.getAllByText('Terlambat', { selector: '.badge' })).toHaveLength(1)
    expect(screen.getByText('1–10 dari 12 pengajuan')).toBeInTheDocument()
  })

  it('asks the server for overdue loans when that tab is chosen, starting from the first page', async () => {
    renderSection()
    await screen.findByText('LPT-001')
    await userEvent.click(screen.getByRole('button', { name: 'Berikutnya' }))
    await waitFor(() => expect(loanApi.search).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1 })))

    await userEvent.click(screen.getByRole('tab', { name: /Terlambat/ }))

    await waitFor(() =>
      expect(loanApi.search).toHaveBeenLastCalledWith({ status: 'OVERDUE', q: '', page: 0, size: 10 }),
    )
  })

  it('sends the search text to the server once typing pauses', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    renderSection()
    await screen.findByText('LPT-001')
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })

    await user.type(screen.getByRole('searchbox', { name: 'Cari pengajuan' }), 'siti')
    expect(loanApi.search).not.toHaveBeenCalledWith(expect.objectContaining({ q: 'siti' }))

    await act(() => vi.advanceTimersByTimeAsync(350))
    await waitFor(() =>
      expect(loanApi.search).toHaveBeenLastCalledWith({ status: 'ALL', q: 'siti', page: 0, size: 10 }),
    )
  })

  it('explains an empty search result', async () => {
    loanApi.search.mockResolvedValue(page([], { totalItems: 0, totalPages: 0 }))
    vi.useFakeTimers({ shouldAdvanceTime: true })
    renderSection()
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })

    await user.type(screen.getByRole('searchbox', { name: 'Cari pengajuan' }), 'zzz')
    await act(() => vi.advanceTimersByTimeAsync(350))

    expect(await screen.findByText('Tidak ada pengajuan yang cocok dengan "zzz".')).toBeInTheDocument()
  })
})
