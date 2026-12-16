import { Navigate, useLocation } from 'react-router'
import { useAuth } from './AuthContext'
import { homePathFor } from './roles'

/**
 * Penjaga rute di sisi tampilan. Ini hanya kenyamanan UI: penegakan sebenarnya ada di backend,
 * yang menolak setiap request ke endpoint di luar hak role-nya dengan 403.
 */
export default function RequireRole({ role, children }) {
  const { user } = useAuth()
  const location = useLocation()

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (user.role !== role) {
    return <Navigate to={homePathFor(user.role)} replace />
  }
  return children
}
