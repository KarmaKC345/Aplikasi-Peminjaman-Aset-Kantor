/** Navigasi halaman. `page` dimulai dari 0; tidak tampil bila semua data muat dalam satu halaman. */
export default function Pagination({ page, totalPages, totalItems, size, onPageChange, itemLabel = 'data' }) {
  if (totalItems === 0) return null
  const from = page * size + 1
  const to = Math.min((page + 1) * size, totalItems)
  return (
    <nav className="pagination" aria-label="Navigasi halaman">
      <span className="pagination-info">
        {from}–{to} dari {totalItems} {itemLabel}
      </span>
      {totalPages > 1 && (
        <span className="pagination-controls">
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={() => onPageChange(page - 1)}
            disabled={page === 0}
          >
            Sebelumnya
          </button>
          <span className="pagination-page" aria-current="page">
            Halaman {page + 1} dari {totalPages}
          </span>
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={() => onPageChange(page + 1)}
            disabled={page >= totalPages - 1}
          >
            Berikutnya
          </button>
        </span>
      )}
    </nav>
  )
}
