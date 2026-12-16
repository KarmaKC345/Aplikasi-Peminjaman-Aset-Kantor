import AssetTag from '../../components/AssetTag'
import { AssetStatusBadge } from '../../components/StatusBadge'

function ListState({ assets }) {
  if (assets.loading && assets.data.length === 0) return <p className="list-state muted">Memuat aset…</p>
  if (assets.error)
    return (
      <p className="list-state text-danger">
        {assets.error}{' '}
        <button type="button" className="link-btn" onClick={assets.reload}>
          Coba lagi
        </button>
      </p>
    )
  if (assets.data.length === 0) return <p className="list-state muted">Belum ada aset yang bisa dipinjam.</p>
  return null
}

export default function AvailableAssets({ assets, onRequest }) {
  return (
    <section className="section">
      <header className="section-head">
        <div>
          <h2>Aset yang bisa dipinjam</h2>
          <p className="muted">Aset yang sedang dipakai orang lain tetap bisa diajukan untuk tanggal lain.</p>
        </div>
      </header>
      <ListState assets={assets} />
      {assets.data.length > 0 && (
        <ul className="asset-grid">
          {assets.data.map((asset) => (
            <li key={asset.id} className="asset-item">
              <AssetTag code={asset.code} />
              <div className="asset-item-body">
                <h3>{asset.name}</h3>
                <p className="muted">{asset.category}</p>
              </div>
              <div className="asset-item-foot">
                <AssetStatusBadge asset={asset} />
                <button type="button" className="btn btn-primary btn-sm" onClick={() => onRequest(asset)}>
                  Ajukan
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
