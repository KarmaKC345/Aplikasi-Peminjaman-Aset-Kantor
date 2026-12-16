import { useMemo, useState } from 'react'
import { parseApiError } from '../../api/client'
import { assetApi } from '../../api/endpoints'
import AssetTag from '../../components/AssetTag'
import ConfirmDialog from '../../components/ConfirmDialog'
import Pagination from '../../components/Pagination'
import SearchField from '../../components/SearchField'
import { AssetStatusBadge } from '../../components/StatusBadge'
import TableState from '../../components/TableState'
import { distinctCategories } from '../../lib/categories'
import { useToast } from '../../components/Toast'
import AssetFormModal from './AssetFormModal'

const PAGE_SIZE = 10

/** Cocok bila kata kunci ada di kode, nama, atau kategori aset (tanpa membedakan huruf besar/kecil). */
function matches(asset, query) {
  return [asset.code, asset.name, asset.category].some((v) => v.toLowerCase().includes(query))
}

/**
 * Tabel aset. Pencarian dan halaman diproses di browser: jumlah aset kantor terbatas, dan daftar
 * lengkapnya tetap dibutuhkan untuk dropdown kategori.
 */
export default function AssetSection({ assets, onChanged }) {
  const toast = useToast()
  const [editing, setEditing] = useState(null) // null = tertutup, {} = tambah, asset = ubah
  const [deleting, setDeleting] = useState(null)
  const [busy, setBusy] = useState(false)
  const categories = useMemo(() => distinctCategories(assets.data), [assets.data])
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)

  const query = search.trim().toLowerCase()
  const filtered = useMemo(
    () => (query ? assets.data.filter((a) => matches(a, query)) : assets.data),
    [assets.data, query],
  )
  const totalPages = Math.ceil(filtered.length / PAGE_SIZE)
  const currentPage = Math.min(page, Math.max(totalPages - 1, 0))
  const rows = filtered.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE)

  const changeSearch = (text) => {
    setSearch(text)
    setPage(0)
  }

  const handleSaved = (_saved, message) => {
    setEditing(null)
    toast.success(message)
    onChanged()
  }

  const confirmDelete = async () => {
    setBusy(true)
    try {
      await assetApi.remove(deleting.id)
      toast.success(`Aset ${deleting.code} berhasil dihapus`)
      setDeleting(null)
      onChanged()
    } catch (error) {
      toast.error(parseApiError(error).message)
      setDeleting(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="section">
      <header className="section-head">
        <div>
          <h2>Daftar aset</h2>
          <p className="muted">{assets.data.length} aset terdaftar</p>
        </div>
        <div className="section-tools">
          <SearchField label="Cari aset" placeholder="Cari kode, nama, atau kategori" value={search} onChange={changeSearch} />
          <button type="button" className="btn btn-primary" onClick={() => setEditing({})}>
            Tambah aset
          </button>
        </div>
      </header>
      <div className="panel">
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Kode</th>
                <th>Nama aset</th>
                <th>Kategori</th>
                <th>Status</th>
                <th className="col-actions">Aksi</th>
              </tr>
            </thead>
            <tbody>
              <TableState
                colSpan={5}
                loading={assets.loading && assets.data.length === 0}
                error={assets.error}
                empty={
                  rows.length === 0 &&
                  (query ? `Tidak ada aset yang cocok dengan "${search.trim()}".` : 'Belum ada aset. Tambahkan aset pertama.')
                }
                onRetry={assets.reload}
              />
              {rows.map((asset) => (
                <tr key={asset.id}>
                  <td><AssetTag code={asset.code} /></td>
                  <td>{asset.name}</td>
                  <td>{asset.category}</td>
                  <td><AssetStatusBadge asset={asset} /></td>
                  <td className="col-actions">
                    <div className="action-group">
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => setEditing(asset)}>
                        Ubah
                      </button>
                      <button type="button" className="btn btn-danger-ghost btn-sm" onClick={() => setDeleting(asset)}>
                        Hapus
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <Pagination
          page={currentPage}
          size={PAGE_SIZE}
          totalPages={totalPages}
          totalItems={filtered.length}
          onPageChange={setPage}
          itemLabel="aset"
        />
      </div>

      {editing && (
        <AssetFormModal
          asset={editing.id ? editing : null}
          categories={categories}
          onClose={() => setEditing(null)}
          onSaved={handleSaved}
        />
      )}
      {deleting && (
        <ConfirmDialog
          title="Hapus aset"
          message={`Hapus ${deleting.name} (${deleting.code})? Aset yang dihapus tidak bisa dikembalikan.`}
          confirmLabel="Hapus"
          tone="danger"
          busy={busy}
          onConfirm={confirmDelete}
          onClose={() => setDeleting(null)}
        />
      )}
    </section>
  )
}
