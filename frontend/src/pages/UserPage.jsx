import { useState } from 'react'
import { useAuth } from '../auth/AuthContext'
import { assetApi, loanApi } from '../api/endpoints'
import AppLayout from '../components/AppLayout'
import { useToast } from '../components/Toast'
import AvailableAssets from '../features/user/AvailableAssets'
import LoanFormModal from '../features/user/LoanFormModal'
import MyLoans from '../features/user/MyLoans'
import { useResource } from '../lib/useResource'

export default function UserPage() {
  const toast = useToast()
  const { user } = useAuth()
  const assets = useResource(assetApi.listAvailable)
  const loans = useResource(loanApi.listMine)
  const [requesting, setRequesting] = useState(null)

  const handleSubmitted = () => {
    setRequesting(null)
    toast.success('Pengajuan terkirim. Admin akan meninjaunya.')
    loans.reload()
  }

  return (
    <AppLayout
      title={`Halo, ${user.fullName.split(' ')[0]}`}
      subtitle="Pilih aset yang ingin dipinjam, lalu pantau persetujuannya di riwayat."
    >
      <AvailableAssets assets={assets} onRequest={setRequesting} />
      <MyLoans loans={loans} onChanged={loans.reload} />
      {requesting && (
        <LoanFormModal asset={requesting} onClose={() => setRequesting(null)} onSubmitted={handleSubmitted} />
      )}
    </AppLayout>
  )
}
