import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { parseApiError } from '../../api/client'
import { loanApi } from '../../api/endpoints'
import AssetTag from '../../components/AssetTag'
import FormField from '../../components/FormField'
import Modal from '../../components/Modal'
import { formatDate } from '../../lib/dates'
import { approveSchema, rejectSchema } from '../../lib/validation'

const MODES = {
  approve: {
    title: 'Setujui pengajuan',
    schema: approveSchema,
    action: loanApi.approve,
    label: 'Setujui',
    tone: 'primary',
    noteLabel: 'Catatan (opsional)',
    placeholder: 'Contoh: Ambil di ruang IT lantai 2',
    success: 'Pengajuan disetujui',
  },
  reject: {
    title: 'Tolak pengajuan',
    schema: rejectSchema,
    action: loanApi.reject,
    label: 'Tolak',
    tone: 'danger',
    noteLabel: 'Alasan penolakan',
    placeholder: 'Contoh: Aset dibutuhkan untuk audit pada tanggal tersebut',
    success: 'Pengajuan ditolak',
  },
}

export default function DecisionModal({ mode, loan, onClose, onDone }) {
  const cfg = MODES[mode]
  const [serverError, setServerError] = useState(null)
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(cfg.schema), defaultValues: { note: '' } })

  const onSubmit = async ({ note }) => {
    setServerError(null)
    try {
      await cfg.action(loan.id, note)
      onDone(cfg.success)
    } catch (error) {
      setServerError(parseApiError(error).message)
    }
  }

  return (
    <Modal
      title={cfg.title}
      onClose={onClose}
      busy={isSubmitting}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={isSubmitting}>
            Batal
          </button>
          <button type="submit" form="decision-form" className={`btn btn-${cfg.tone}`} disabled={isSubmitting}>
            {isSubmitting ? 'Memproses…' : cfg.label}
          </button>
        </>
      }
    >
      <dl className="summary">
        <div><dt>Peminjam</dt><dd>{loan.borrower.fullName}</dd></div>
        <div><dt>Aset</dt><dd><AssetTag code={loan.asset.code} /> {loan.asset.name}</dd></div>
        <div><dt>Periode</dt><dd>{formatDate(loan.borrowDate)} – {formatDate(loan.returnDate)}</dd></div>
        <div><dt>Keperluan</dt><dd>{loan.purpose}</dd></div>
      </dl>
      <form id="decision-form" onSubmit={handleSubmit(onSubmit)} noValidate>
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        <FormField label={cfg.noteLabel} error={errors.note?.message} required={mode === 'reject'}>
          <textarea rows={3} maxLength={255} placeholder={cfg.placeholder} {...register('note')} />
        </FormField>
      </form>
    </Modal>
  )
}
