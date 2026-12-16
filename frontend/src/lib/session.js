// Penyimpanan sesi di localStorage agar tetap login saat halaman di-refresh.
// Trade-off: rentan dibaca bila ada XSS. Alternatif yang lebih kuat adalah cookie httpOnly + proteksi CSRF.
const KEY = 'asset-loan.session'

export function loadSession() {
  try {
    const raw = localStorage.getItem(KEY)
    if (!raw) return null
    const session = JSON.parse(raw)
    if (!session?.token || !session?.user || new Date(session.expiresAt) <= new Date()) {
      localStorage.removeItem(KEY)
      return null
    }
    return session
  } catch {
    localStorage.removeItem(KEY)
    return null
  }
}

export function saveSession(session) {
  localStorage.setItem(KEY, JSON.stringify(session))
}

export function clearSession() {
  localStorage.removeItem(KEY)
}
