import { zodResolver } from '@hookform/resolvers/zod'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { parseApiError } from '../../api/client'
import { assetApi, loanApi } from '../../api/endpoints'
import AssetTag from '../../components/AssetTag'
import FormField from '../../components/FormField'
import Modal from '../../components/Modal'
import { LoanStatusBadge } from '../../components/StatusBadge'
import { formatDate, rangesOverlap, todayIso } from '../../lib/dates'
import { makeLoanSchema } from '../../lib/validation'

export const OVERLAP_MESSAGE = 'Aset sudah diajukan atau dipinjam pada rentang tanggal tersebut. Pilih tanggal lain.'

export default function LoanFormModal({ asset, onClose, onSubmitted }) {
  const today = todayIso()
  const schema = useMemo(() => makeLoanSchema(today), [today])
  const [bookings, setBookings] = useState({ items: [], loading: true, error: null })
  const [serverError, setServerError] = useState(null)
  const {
    register,
    handleSubmit,
    subscribe,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { borrowDate: today, returnDate: today, purpose: '' },
  })

  const loadBookings = useCallback(
    () =>
      assetApi.bookings(asset.id).then(
        (items) => ({ items, loading: false, error: null }),
        (error) => ({ items: [], loading: false, error: parseApiError(error).message }),
      ),
    [asset.id],
  )

  useEffect(() => {
    let active = true
    loadBookings().then((next) => active && setBookings(next))
    return () => {
      active = false
    }
  }, [loadBookings])

  // Salin tanggal ke state lewat subscription, agar peringatan bentrok selalu mengikuti input terbaru.
  const [range, setRange] = useState({ borrowDate: today, returnDate: today })
  useEffect(
    () =>
      subscribe({
        name: ['borrowDate', 'returnDate'],
        formState: { values: true },
        callback: ({ values }) => setRange({ borrowDate: values.borrowDate, returnDate: values.returnDate }),
      }),
    [subscribe],
  )
  const { borrowDate, returnDate } = range
  const clash = useMemo(
    () =>
      borrowDate && returnDate && returnDate >= borrowDate
        ? bookings.items.find((b) => rangesOverlap(borrowDate, returnDate, b.borrowDate, b.returnDate))
        : null,
    [bookings.items, borrowDate, returnDate],
  )

  const onSubmit = async (values) => {
    setServerError(null)
    if (clash) {
      setError('borrowDate', { message: OVERLAP_MESSAGE })
      return
    }
    try {
      await loanApi.submit({ assetId: asset.id, ...values })
      onSubmitted()
    } catch (error) {
      const { message, fieldErrors } = parseApiError(error)
      Object.entries(fieldErrors).forEach(([field, msg]) => setError(field, { message: msg }))
      setServerError(message)
      // Bentrok dengan pengajuan yang dibuat orang lain sejak pop-up dibuka: tampilkan jadwal terbaru.
      if (error?.response?.status === 409) {
        setBookings(await loadBookings())
      }
    }
  }

  return (
    <Modal
      title="Ajukan peminjaman"
      onClose={onClose}
      busy={isSubmitting}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={isSubmitting}>
            Batal
          </button>
          <button type="submit" form="loan-form" className="btn btn-primary" disabled={isSubmitting}>
            {isSubmitting ? 'Mengirim…' : 'Kirim pengajuan'}
          </button>
        </>
      }
    >
      <div className="asset-chip">
        <AssetTag code={asset.code} />
        <div>
          <strong>{asset.name}</strong>
          <span className="muted">{asset.category}</span>
        </div>
      </div>

      <div className="bookings">
        <h3>Sudah dipesan</h3>
        {bookings.loading && <p className="muted small">Memuat jadwal…</p>}
        {bookings.error && <p className="text-danger small">{bookings.error}</p>}
        {!bookings.loading && !bookings.error && bookings.items.length === 0 && (
          <p className="muted small">Belum ada jadwal. Semua tanggal masih kosong.</p>
        )}
        {bookings.items.length > 0 && (
          <ul>
            {bookings.items.map((b) => (
              <li key={`${b.borrowDate}-${b.returnDate}-${b.status}`}>
                {formatDate(b.borrowDate)} – {formatDate(b.returnDate)} <LoanStatusBadge status={b.status} />
              </li>
            ))}
          </ul>
        )}
      </div>

      <form id="loan-form" onSubmit={handleSubmit(onSubmit)} noValidate>
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        {clash && !serverError && (
          <div className="alert alert-warning" role="alert">
            Bentrok dengan jadwal {formatDate(clash.borrowDate)} – {formatDate(clash.returnDate)}. Pilih tanggal lain.
          </div>
        )}
        <div className="form-grid">
          <FormField label="Tanggal pinjam" error={errors.borrowDate?.message} required>
            <input type="date" min={today} {...register('borrowDate')} />
          </FormField>
          <FormField label="Tanggal kembali" error={errors.returnDate?.message} required>
            <input type="date" min={borrowDate || today} {...register('returnDate')} />
          </FormField>
        </div>
        <FormField label="Keperluan" error={errors.purpose?.message} hint="Minimal 5 karakter." required>
          <textarea rows={3} maxLength={255} placeholder="Contoh: Presentasi ke klien PT ABC" {...register('purpose')} />
        </FormField>
      </form>
    </Modal>
  )
}
