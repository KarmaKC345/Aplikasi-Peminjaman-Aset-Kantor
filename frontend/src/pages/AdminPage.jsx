import { useCallback, useState } from 'react'
import { assetApi } from '../api/endpoints'
import AppLayout from '../components/AppLayout'
import AssetSection from '../features/admin/AssetSection'
import LoanSection from '../features/admin/LoanSection'
import { useResource } from '../lib/useResource'

export default function AdminPage() {
  const assets = useResource(assetApi.listAll)
  const { reload: reloadAssets } = assets
  const [loansVersion, setLoansVersion] = useState(0)

  // Keputusan atas pengajuan mengubah status "sedang dipinjam" pada aset, dan perubahan aset mengubah
  // nama/kode yang tampil di tabel pengajuan, jadi keduanya selalu dimuat ulang bersama.
  const refreshAll = useCallback(() => {
    reloadAssets()
    setLoansVersion((v) => v + 1)
  }, [reloadAssets])

  return (
    <AppLayout title="Dashboard admin" subtitle="Kelola aset kantor dan putuskan pengajuan peminjaman.">
      <LoanSection version={loansVersion} onChanged={refreshAll} />
      <AssetSection assets={assets} onChanged={refreshAll} />
    </AppLayout>
  )
}
