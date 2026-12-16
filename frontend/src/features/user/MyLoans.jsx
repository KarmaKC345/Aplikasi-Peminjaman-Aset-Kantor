import { useState } from 'react'
import { parseApiError } from '../../api/client'
import { loanApi } from '../../api/endpoints'
import AssetTag from '../../components/AssetTag'
import ConfirmDialog from '../../components/ConfirmDialog'
import { LoanStatusBadge } from '../../components/StatusBadge'
import TableState from '../../components/TableState'
import { useToast } from '../../components/Toast'
import { formatDate, formatDateTime } from '../../lib/dates'

/** Riwayat milik user. Pengajuan yang masih menunggu bisa dibatalkan sendiri. */
export default function MyLoans({ loans, onChanged }) {
  const toast = useToast()
  const [cancelling, setCancelling] = useState(null)
  const [busy, setBusy] = useState(false)

  const overdueCount = loans.data.filter((l) => l.overdue).length

  const confirmCancel = async () => {
    setBusy(true)
    try {
      await loanApi.cancel(cancelling.id)
      toast.success(`Pengajuan ${cancelling.asset.code} dibatalkan`)
      setCancelling(null)
      onChanged()
    } catch (error) {
      toast.error(parseApiError(error).message)
      setCancelling(null)
      onChanged()
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="section">
      <header className="section-head">
        <div>
          <h2>Riwayat pengajuan saya</h2>
          <p className={overdueCount ? 'text-danger' : 'muted'}>
            {overdueCount
              ? `${overdueCount} aset sudah lewat tanggal kembali. Segera kembalikan ke admin.`
              : 'Pengajuan terbaru tampil paling atas.'}
          </p>
        </div>
      </header>
      <div className="panel table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>Diajukan</th>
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
              loading={loans.loading && loans.data.length === 0}
              error={loans.error}
              empty={loans.data.length === 0 && 'Belum ada pengajuan. Pilih aset di atas untuk mulai meminjam.'}
              onRetry={loans.reload}
            />
            {loans.data.map((loan) => (
              <tr key={loan.id} className={loan.overdue ? 'row-overdue' : undefined}>
                <td className="nowrap">{formatDateTime(loan.createdAt)}</td>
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
                <td className="cell-wrap">{loan.adminNote ?? <span className="muted">-</span>}</td>
                <td className="col-actions">
                  {loan.status === 'PENDING' ? (
                    <button type="button" className="btn btn-danger-ghost btn-sm" onClick={() => setCancelling(loan)}>
                      Batalkan
                    </button>
                  ) : (
                    <span className="muted small">-</span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {cancelling && (
        <ConfirmDialog
          title="Batalkan pengajuan"
          message={`Batalkan pengajuan ${cancelling.asset.name} (${cancelling.asset.code}) untuk ${formatDate(cancelling.borrowDate)} – ${formatDate(cancelling.returnDate)}? Tanggal tersebut akan tersedia lagi untuk orang lain.`}
          confirmLabel="Ya, batalkan"
          tone="danger"
          busy={busy}
          onConfirm={confirmCancel}
          onClose={() => setCancelling(null)}
        />
      )}
    </section>
  )
}
