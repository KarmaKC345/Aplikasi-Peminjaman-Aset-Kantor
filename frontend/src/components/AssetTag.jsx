import Barcode from './Barcode'

/**
 * Kode aset ditampilkan seperti stiker label inventaris yang ditempel di perangkat kantor.
 * `size="lg"` dipakai sebagai ilustrasi di halaman login, lengkap dengan barcode Code 128 asli.
 */
export default function AssetTag({ code, size = 'sm', caption }) {
  return (
    <span className={`asset-tag asset-tag-${size}`}>
      {caption && <span className="asset-tag-caption">{caption}</span>}
      <span className="asset-tag-code">{code}</span>
      {size === 'lg' && <Barcode value={code} />}
    </span>
  )
}
