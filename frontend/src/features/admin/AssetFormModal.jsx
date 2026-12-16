import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { parseApiError } from '../../api/client'
import { assetApi } from '../../api/endpoints'
import FormField from '../../components/FormField'
import Modal from '../../components/Modal'
import { ControlledSelect } from '../../components/Select'
import { assetSchema } from '../../lib/validation'
import CategoryPicker from './CategoryPicker'

const STATUS_OPTIONS = [
  { value: 'AVAILABLE', label: 'Tersedia' },
  { value: 'UNAVAILABLE', label: 'Tidak tersedia' },
]

/**
 * Form tambah (asset = null) atau ubah aset. `categories` adalah kategori yang sudah dipakai aset lain,
 * ditawarkan sebagai saran; admin tetap boleh mengetik kategori baru.
 */
export default function AssetFormModal({ asset, categories = [], onClose, onSaved }) {
  const isEdit = Boolean(asset)
  const [serverError, setServerError] = useState(null)
  // Belum ada kategori sama sekali: langsung tampilkan field kategori baru.
  const [addingCategory, setAddingCategory] = useState(categories.length === 0)
  const {
    register,
    handleSubmit,
    control,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(assetSchema),
    defaultValues: {
      code: asset?.code ?? '',
      name: asset?.name ?? '',
      category: asset?.category ?? '',
      status: asset?.status ?? 'AVAILABLE',
    },
  })

  const onSubmit = async (values) => {
    setServerError(null)
    try {
      const saved = isEdit ? await assetApi.update(asset.id, values) : await assetApi.create(values)
      onSaved(saved, isEdit ? 'Aset berhasil diperbarui' : 'Aset berhasil ditambahkan')
    } catch (error) {
      const { message, fieldErrors } = parseApiError(error)
      Object.entries(fieldErrors).forEach(([field, msg]) => setError(field, { message: msg }))
      setServerError(message)
    }
  }

  return (
    <Modal
      title={isEdit ? 'Ubah aset' : 'Tambah aset'}
      onClose={onClose}
      busy={isSubmitting}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={isSubmitting}>
            Batal
          </button>
          <button type="submit" form="asset-form" className="btn btn-primary" disabled={isSubmitting}>
            {isSubmitting ? 'Menyimpan…' : 'Simpan'}
          </button>
        </>
      }
    >
      <form id="asset-form" onSubmit={handleSubmit(onSubmit)} noValidate>
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        <div className="form-grid">
          <FormField label="Kode aset" error={errors.code?.message} hint="Contoh: LPT-003" required>
            <input type="text" maxLength={50} {...register('code')} />
          </FormField>
          <FormField
            label="Kategori"
            error={errors.category?.message}
            hint={addingCategory ? 'Ketik nama kategori baru.' : undefined}
            required
          >
            <CategoryPicker
              control={control}
              categories={categories}
              adding={addingCategory}
              onAddingChange={setAddingCategory}
            />
          </FormField>
        </div>
        <FormField label="Nama aset" error={errors.name?.message} required>
          <input type="text" maxLength={100} {...register('name')} />
        </FormField>
        <FormField
          label="Status ketersediaan"
          error={errors.status?.message}
          hint="Pilih Tidak tersedia bila aset rusak atau sedang diperbaiki."
          required
        >
          <ControlledSelect control={control} name="status" options={STATUS_OPTIONS} />
        </FormField>
      </form>
    </Modal>
  )
}
