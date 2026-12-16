import { useCallback, useEffect, useState } from 'react'
import { parseApiError } from '../../api/client'
import { loanApi } from '../../api/endpoints'
import AssetTag from '../../components/AssetTag'
import ConfirmDialog from '../../components/ConfirmDialog'
import Pagination from '../../components/Pagination'
import SearchField from '../../components/SearchField'
import { LoanStatusBadge } from '../../components/StatusBadge'
import TableState from '../../components/TableState'
import { useToast } from '../../components/Toast'
import { formatDate, formatDateTime } from '../../lib/dates'
import { useResource } from '../../lib/useResource'
import DecisionModal from './DecisionModal'

const PAGE_SIZE = 10
const SEARCH_DELAY_MS = 300

const FILTERS = [
  { key: 'ALL', label: 'Semua', count: 'all' },
  { key: 'PENDING', label: 'Menunggu', count: 'pending' },
  { key: 'APPROVED', label: 'Disetujui', count: 'approved' },
  { key: 'OVERDUE', label: 'Terlambat', count: 'overdue' },
  { key: 'REJECTED', label: 'Ditolak', count: 'rejected' },
  { key: 'RETURNED', label: 'Dikembalikan', count: 'returned' },
  { key: 'CANCELLED', label: 'Dibatalkan', count: 'cancelled' },
]

const EMPTY_PAGE = { items: [], page: 0, size: PAGE_SIZE, totalItems: 0, totalPages: 0 }

/** Muat satu halaman; bila halaman itu kosong karena data berkurang, pindah ke halaman terakhir yang ada. */
async function fetchPage(params) {
  const result = await loanApi.search(params)
  if (result.items.length === 0 && result.totalPages > 0 && params.page >= result.totalPages) {
    return loanApi.search({ ...params, page: result.totalPages - 1 })
  }
  return result
}

function summaryLine(summary) {
  if (!summary) return 'Memuat ringkasan…'
  const parts = []
  if (summary.pending) parts.push(`${summary.pending} menunggu keputusan`)
  if (summary.overdue) parts.push(`${summary.overdue} terlambat dikembalikan`)
  return parts.length ? parts.join(', ') : 'Tidak ada yang perlu ditindaklanjuti'
}

/**
 * Tabel pengajuan admin. Filter, pencarian, dan halaman diproses di server.
 * `version` berubah setiap ada perubahan data di halaman ini, untuk memicu pemuatan ulang.
 */
export default function LoanSection({ version, onChanged }) {
  const toast = useToast()
  const [filter, setFilter] = useState('ALL')
  const [searchText, setSearchText] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [decision, setDecision] = useState(null) // { mode, loan }
  const [returning, setReturning] = useState(null)
  const [busy, setBusy] = useState(false)

  // Kata kunci diteruskan ke server setelah pengguna berhenti mengetik sejenak.
  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(searchText.trim())
      setPage(0)
    }, SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [searchText])

  const fetchLoans = useCallback(
    () => fetchPage({ status: filter, q: query, page, size: PAGE_SIZE }),
    // version sengaja ikut: perubahan data memicu pemuatan ulang dengan filter yang sama
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [filter, query, page, version],
  )
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const fetchSummary = useCallback(() => loanApi.summary(), [version])
  const loans = useResource(fetchLoans)
  const summary = useResource(fetchSummary)

  const result = Array.isArray(loans.data) ? EMPTY_PAGE : loans.data
  const counts = Array.isArray(summary.data) ? null : summary.data

  const chooseFilter = (key) => {
    setFilter(key)
    setPage(0)
  }

  const handleDone = (message) => {
    setDecision(null)
    toast.success(message)
    onChanged()
  }

  const confirmReturn = async () => {
    setBusy(true)
    try {
      await loanApi.markReturned(returning.id)
      toast.success(`${returning.asset.code} ditandai sudah dikembalikan`)
      setReturning(null)
      onChanged()
    } catch (error) {
      toast.error(parseApiError(error).message)
      setReturning(null)
    } finally {
      setBusy(false)
    }
  }

  const emptyMessage = query
    ? `Tidak ada pengajuan yang cocok dengan "${query}".`
    : 'Tidak ada pengajuan pada filter ini.'

  return (
    <section className="section">
      <header className="section-head">
        <div>
          <h2>Pengajuan peminjaman</h2>
          <p className="muted">{summaryLine(counts)}</p>
        </div>
        <SearchField
          label="Cari pengajuan"
          placeholder="Cari peminjam, aset, atau keperluan"
          value={searchText}
          onChange={setSearchText}
        />
      </header>
      <div className="tabs" role="tablist" aria-label="Filter status pengajuan">
        {FILTERS.map((f) => (
          <button
            key={f.key}
            type="button"
            role="tab"
            aria-selected={filter === f.key}
            className={`tab${filter === f.key ? ' tab-active' : ''}${f.key === 'OVERDUE' && counts?.overdue ? ' tab-alert' : ''}`}
            onClick={() => chooseFilter(f.key)}
          >
            {f.label}
            <span className="tab-count">{counts ? counts[f.count] : '–'}</span>
          </button>
        ))}
      </div>
      <div className="panel">
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Peminjam</th>
                <th>Aset</th>
                <th>Periode</th>
                <th>Keperluan</th>
                <th>Status</th>
                <th>Catatan admin</th>
                <th className="col-actions">Aksi</th>
              </tr>
            </thead>
            <tbody>
              <TableState
                colSpan={7}
                loading={loans.loading && result.items.length === 0}
                error={loans.error}
                empty={result.items.length === 0 && emptyMessage}
                onRetry={loans.reload}
              />
              {result.items.map((loan) => (
                <tr key={loan.id} className={loan.overdue ? 'row-overdue' : undefined}>
                  <td className="cell-person">
                    {loan.borrower.fullName}
                    <div className="cell-sub">Diajukan {formatDateTime(loan.createdAt)}</div>
                  </td>
                  <td className="cell-asset">
                    <AssetTag code={loan.asset.code} />
                    <div className="cell-sub">{loan.asset.name}</div>
                  </td>
                  <td className="nowrap">
                    {formatDate(loan.borrowDate)} – {formatDate(loan.returnDate)}
                  </td>
                  <td className="cell-wrap">{loan.purpose}</td>
                  <td>
                    <LoanStatusBadge status={loan.status} overdue={loan.overdue} />
                  </td>
                  <td className="cell-wrap">
                    {loan.adminNote ?? <span className="muted">-</span>}
                    {loan.decidedBy && <div className="cell-sub">oleh {loan.decidedBy}</div>}
                  </td>
                  <td className="col-actions">
                    <div className="action-group">
                      {loan.status === 'PENDING' && (
                        <>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => setDecision({ mode: 'approve', loan })}
                          >
                            Setujui
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger-ghost btn-sm"
                            onClick={() => setDecision({ mode: 'reject', loan })}
                          >
                            Tolak
                          </button>
                        </>
                      )}
                      {loan.status === 'APPROVED' && (
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => setReturning(loan)}>
                          Tandai dikembalikan
                        </button>
                      )}
                      {['REJECTED', 'RETURNED', 'CANCELLED'].includes(loan.status) && (
                        <span className="muted small">Selesai</span>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <Pagination
          page={result.page}
          size={result.size}
          totalPages={result.totalPages}
          totalItems={result.totalItems}
          onPageChange={setPage}
          itemLabel="pengajuan"
        />
      </div>

      {decision && (
        <DecisionModal
          mode={decision.mode}
          loan={decision.loan}
          onClose={() => setDecision(null)}
          onDone={handleDone}
        />
      )}
      {returning && (
        <ConfirmDialog
          title="Tandai sudah dikembalikan"
          message={`${returning.asset.name} (${returning.asset.code}) sudah diterima kembali dari ${returning.borrower.fullName}?`}
          confirmLabel="Ya, sudah dikembalikan"
          busy={busy}
          onConfirm={confirmReturn}
          onClose={() => setReturning(null)}
        />
      )}
    </section>
  )
}
