import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { AuthProvider, useAuth } from './auth/AuthContext'
import RequireRole from './auth/RequireRole'
import { ROLES, homePathFor } from './auth/roles'
import { ToastProvider } from './components/Toast'
import AdminPage from './pages/AdminPage'
import LoginPage from './pages/LoginPage'
import UserPage from './pages/UserPage'

function HomeRedirect() {
  const { user } = useAuth()
  return <Navigate to={user ? homePathFor(user.role) : '/login'} replace />
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/admin"
        element={
          <RequireRole role={ROLES.ADMIN}>
            <AdminPage />
          </RequireRole>
        }
      />
      <Route
        path="/user"
        element={
          <RequireRole role={ROLES.USER}>
            <UserPage />
          </RequireRole>
        }
      />
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  )
}
