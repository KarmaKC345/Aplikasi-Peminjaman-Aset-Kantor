/** Baris penampung untuk kondisi memuat, galat, atau kosong di dalam <tbody>. */
export default function TableState({ colSpan, loading, error, empty, onRetry }) {
  let content = null
  if (loading) content = <span className="muted">Memuat data…</span>
  else if (error)
    content = (
      <span className="text-danger">
        {error}{' '}
        {onRetry && (
          <button type="button" className="link-btn" onClick={onRetry}>
            Coba lagi
          </button>
        )}
      </span>
    )
  else if (empty) content = <span className="muted">{empty}</span>
  if (!content) return null
  return (
    <tr>
      <td colSpan={colSpan} className="table-state">
        {content}
      </td>
    </tr>
  )
}
