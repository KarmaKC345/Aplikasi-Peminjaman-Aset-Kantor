import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { setUnauthorizedHandler } from '../api/client'
import { authApi } from '../api/endpoints'
import { clearSession, loadSession, saveSession } from '../lib/session'

const AuthContext = createContext(null)

export const SESSION_EXPIRED_NOTICE = 'Sesi Anda telah berakhir. Silakan login kembali.'

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => loadSession())
  const [notice, setNotice] = useState(null)

  const expire = useCallback(() => {
    clearSession()
    setSession(null)
    setNotice(SESSION_EXPIRED_NOTICE)
  }, [])

  // Server menolak token (kedaluwarsa / sudah logout di tab lain) → keluar dari aplikasi.
  useEffect(() => {
    setUnauthorizedHandler(expire)
    return () => setUnauthorizedHandler(() => {})
  }, [expire])

  // Keluar otomatis tepat saat token kedaluwarsa, tanpa menunggu request berikutnya gagal.
  useEffect(() => {
    if (!session) return undefined
    const ms = new Date(session.expiresAt).getTime() - Date.now()
    const timer = setTimeout(expire, Math.max(ms, 0))
    return () => clearTimeout(timer)
  }, [session, expire])

  const login = useCallback(async (username, password) => {
    const data = await authApi.login({ username, password })
    const next = { token: data.token, expiresAt: data.expiresAt, user: data.user }
    saveSession(next)
    setNotice(null)
    setSession(next)
    return next.user
  }, [])

  const logout = useCallback(async () => {
    try {
      // Mencabut token di server. Bila gagal (mis. server mati), sesi lokal tetap dihapus:
      // pengguna yang menekan "Keluar" harus benar-benar keluar dari tampilan.
      await authApi.logout()
    } catch (error) {
      console.warn('Logout di server gagal, sesi lokal tetap dihapus', error)
    } finally {
      clearSession()
      setSession(null)
    }
  }, [])

  const value = useMemo(
    () => ({ user: session?.user ?? null, login, logout, notice, clearNotice: () => setNotice(null) }),
    [session, login, logout, notice],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth harus dipakai di dalam <AuthProvider>')
  return ctx
}
