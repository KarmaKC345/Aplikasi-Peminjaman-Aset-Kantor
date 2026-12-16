const LOAN = {
  PENDING: { label: 'Menunggu', tone: 'warning' },
  APPROVED: { label: 'Disetujui', tone: 'success' },
  REJECTED: { label: 'Ditolak', tone: 'danger' },
  RETURNED: { label: 'Dikembalikan', tone: 'neutral' },
  CANCELLED: { label: 'Dibatalkan', tone: 'neutral' },
}

/** Status pengajuan; peminjaman yang lewat tanggal kembali diberi penanda "Terlambat" di sampingnya. */
export function LoanStatusBadge({ status, overdue = false }) {
  const s = LOAN[status] ?? { label: status, tone: 'neutral' }
  return (
    <span className="badge-group">
      <span className={`badge badge-${s.tone}`}>{s.label}</span>
      {overdue && <span className="badge badge-overdue">Terlambat</span>}
    </span>
  )
}

/** Status aset gabungan: ketersediaan dari admin + "sedang dipinjam" yang diturunkan dari peminjaman. */
export function AssetStatusBadge({ asset }) {
  if (asset.status === 'UNAVAILABLE') return <span className="badge badge-neutral">Tidak tersedia</span>
  if (asset.onLoan) return <span className="badge badge-info">Sedang dipinjam</span>
  return <span className="badge badge-success">Tersedia</span>
}
