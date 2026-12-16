import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useAuth } from '../auth/AuthContext'

export default function AppLayout({ title, subtitle, children }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [leaving, setLeaving] = useState(false)

  const handleLogout = async () => {
    setLeaving(true)
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <span className="brand">
            <span className="brand-mark" aria-hidden="true" />
            Pinjam Aset
          </span>
          <div className="topbar-user">
            <span className="user-meta">
              <span className="user-name">{user.fullName}</span>
              <span className="user-role">{user.role === 'ADMIN' ? 'Admin' : 'Karyawan'}</span>
            </span>
            <button type="button" className="btn btn-on-dark btn-sm" onClick={handleLogout} disabled={leaving}>
              {leaving ? 'Keluar…' : 'Keluar'}
            </button>
          </div>
        </div>
      </header>
      <main className="page">
        <div className="page-heading">
          <h1>{title}</h1>
          {subtitle && <p>{subtitle}</p>}
        </div>
        {children}
      </main>
    </div>
  )
}
