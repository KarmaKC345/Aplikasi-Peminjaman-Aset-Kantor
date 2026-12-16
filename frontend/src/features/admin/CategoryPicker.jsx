import { Controller } from 'react-hook-form'
import Select from '../../components/Select'

const NEW_CATEGORY = '__new__'

/**
 * Dropdown kategori: berisi kategori yang sudah dipakai aset lain, ditambah pilihan "Kategori baru…"
 * yang menggantinya dengan field teks. Menerima id dan atribut aria dari FormField, lalu meneruskannya
 * ke kontrol yang sedang tampil.
 */
export default function CategoryPicker({ control, categories, adding, onAddingChange, ...fieldProps }) {
  const options = [
    ...categories.map((c) => ({ value: c, label: c })),
    { value: NEW_CATEGORY, label: '+ Kategori baru…', separated: categories.length > 0 },
  ]

  return (
    <Controller
      control={control}
      name="category"
      render={({ field }) =>
        adding ? (
          <div className="category-new">
            <input
              {...fieldProps}
              ref={field.ref}
              type="text"
              maxLength={50}
              autoFocus
              placeholder="Contoh: Monitor"
              value={field.value}
              onChange={field.onChange}
              onBlur={field.onBlur}
            />
            {categories.length > 0 && (
              <button
                type="button"
                className="link-btn"
                onClick={() => {
                  field.onChange('')
                  onAddingChange(false)
                }}
              >
                Pilih dari daftar
              </button>
            )}
          </div>
        ) : (
          <Select
            {...fieldProps}
            buttonRef={field.ref}
            options={options}
            value={field.value}
            placeholder="Pilih kategori"
            onBlur={field.onBlur}
            onChange={(next) => {
              if (next === NEW_CATEGORY) {
                field.onChange('')
                onAddingChange(true)
              } else {
                field.onChange(next)
              }
            }}
          />
        )
      }
    />
  )
}
