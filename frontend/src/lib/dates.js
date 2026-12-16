const OFFICE_TZ = 'Asia/Jakarta'

/** Tanggal hari ini di zona kantor, format YYYY-MM-DD — sama dengan cara backend menghitung "hari ini". */
export function todayIso(now = new Date()) {
  return new Intl.DateTimeFormat('en-CA', { timeZone: OFFICE_TZ }).format(now)
}

const dateFmt = new Intl.DateTimeFormat('id-ID', { day: 'numeric', month: 'short', year: 'numeric' })
const dateTimeFmt = new Intl.DateTimeFormat('id-ID', {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit',
})

/** "2026-12-16" → "16 Des 2026". Diparse sebagai tanggal lokal agar tidak bergeser sehari. */
export function formatDate(iso) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-').map(Number)
  return dateFmt.format(new Date(y, m - 1, d))
}

export function formatDateTime(iso) {
  if (!iso) return '-'
  return dateTimeFmt.format(new Date(iso))
}

/** Rentang dua tanggal inklusif beririsan? Sama persis dengan query bentrok di backend. */
export function rangesOverlap(aStart, aEnd, bStart, bEnd) {
  return aStart <= bEnd && aEnd >= bStart
}
