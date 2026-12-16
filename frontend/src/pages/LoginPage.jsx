import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { parseApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { homePathFor } from '../auth/roles'
import AssetTag from '../components/AssetTag'
import FormField from '../components/FormField'
import { loginSchema } from '../lib/validation'

export default function LoginPage() {
  const { user, login, notice, clearNotice } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [serverError, setServerError] = useState(null)
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(loginSchema), defaultValues: { username: '', password: '' } })

  if (user) return <Navigate to={homePathFor(user.role)} replace />

  const onSubmit = async ({ username, password }) => {
    setServerError(null)
    clearNotice()
    try {
      const loggedIn = await login(username, password)
      const home = homePathFor(loggedIn.role)
      // Kembali ke halaman yang tadi dituju, hanya bila memang milik role ini.
      const from = location.state?.from
      navigate(from === home ? from : home, { replace: true })
    } catch (error) {
      setServerError(parseApiError(error).message)
    }
  }

  return (
    <div className="login-screen">
      <section className="login-intro">
        <span className="brand">
          <span className="brand-mark" aria-hidden="true" />
          Pinjam Aset
        </span>
        <div className="login-hero">
          <AssetTag code="LPT-001" size="lg" caption="Inventaris kantor" />
          <h1>Pinjam laptop, proyektor, atau kamera kantor tanpa formulir kertas.</h1>
          <p>Pilih tanggalnya, kirim pengajuan, lalu pantau sampai admin menyetujuinya.</p>
        </div>
      </section>

      <section className="login-panel">
        <div className="login-form">
          <h2>Masuk</h2>
          <p className="muted">Gunakan akun kantor Anda.</p>

          {notice && !serverError && <div className="alert alert-warning">{notice}</div>}
          {serverError && (
            <div className="alert alert-danger" role="alert">
              {serverError}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} noValidate>
            <FormField label="Username" error={errors.username?.message} required>
              <input type="text" autoComplete="username" autoFocus {...register('username')} />
            </FormField>
            <FormField label="Password" error={errors.password?.message} required>
              <input type="password" autoComplete="current-password" {...register('password')} />
            </FormField>
            <button type="submit" className="btn btn-primary btn-block" disabled={isSubmitting}>
              {isSubmitting ? 'Memeriksa…' : 'Masuk'}
            </button>
          </form>

          <details className="demo-accounts">
            <summary>Akun demo untuk pengujian</summary>
            <dl>
              <div><dt>Admin</dt><dd>admin / admin123</dd></div>
              <div><dt>Karyawan</dt><dd>budi / user123</dd></div>
              <div><dt>Karyawan</dt><dd>siti / user123</dd></div>
            </dl>
          </details>
        </div>
      </section>
    </div>
  )
}
