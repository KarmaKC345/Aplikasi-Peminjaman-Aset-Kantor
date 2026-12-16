import { useId, useState } from 'react'
import { Controller } from 'react-hook-form'

/**
 * Dropdown pilih-saja dengan daftar yang bisa diberi gaya (pengganti <select>, yang popup-nya digambar
 * browser). Mengikuti pola ARIA "select-only combobox": Enter/Spasi/panah membuka, panah/Home/End
 * berpindah, Enter/Spasi memilih, Esc menutup, dan mengetik huruf melompat ke pilihan berawalan huruf itu.
 *
 * @param options daftar { value, label, separated? }; `separated` memberi garis pemisah di atasnya.
 */
export default function Select({ options, value, onChange, onBlur, placeholder, buttonRef, ...buttonProps }) {
  const listId = useId()
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(-1)

  const selectedIndex = options.findIndex((o) => o.value === value)
  const selected = options[selectedIndex]

  const openList = (index = selectedIndex >= 0 ? selectedIndex : 0) => {
    setOpen(true)
    setActive(index)
  }
  const close = () => {
    setOpen(false)
    setActive(-1)
  }
  const choose = (option) => {
    close()
    onChange(option.value)
  }
  const jumpToLetter = (letter) => {
    const start = active >= 0 ? active + 1 : 0
    const ordered = [...options.slice(start), ...options.slice(0, start)]
    const hit = ordered.find((o) => o.label.toLowerCase().startsWith(letter))
    if (hit) openList(options.indexOf(hit))
  }

  const handleKeyDown = (e) => {
    const last = options.length - 1
    if (!open) {
      if (['Enter', ' ', 'ArrowDown', 'ArrowUp'].includes(e.key)) {
        e.preventDefault()
        openList()
      } else if (e.key.length === 1 && /\S/.test(e.key)) {
        jumpToLetter(e.key.toLowerCase())
      }
      return
    }
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      setActive((i) => Math.min(i + 1, last))
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      setActive((i) => Math.max(i - 1, 0))
    } else if (e.key === 'Home' || e.key === 'End') {
      e.preventDefault()
      setActive(e.key === 'Home' ? 0 : last)
    } else if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      if (active >= 0) choose(options[active])
    } else if (e.key === 'Escape') {
      // Hanya menutup daftar; jangan sampai ikut menutup pop-up form.
      e.preventDefault()
      e.stopPropagation()
      close()
    } else if (e.key === 'Tab') {
      close()
    } else if (e.key.length === 1 && /\S/.test(e.key)) {
      jumpToLetter(e.key.toLowerCase())
    }
  }

  return (
    <div className={`select${open ? ' is-open' : ''}`}>
      <button
        {...buttonProps}
        ref={buttonRef}
        type="button"
        role="combobox"
        className="select-trigger"
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={listId}
        aria-activedescendant={open && active >= 0 ? `${listId}-${active}` : undefined}
        onClick={() => (open ? close() : openList())}
        onKeyDown={handleKeyDown}
        onBlur={() => {
          close()
          onBlur?.()
        }}
      >
        <span className={selected ? undefined : 'select-placeholder'}>{selected ? selected.label : placeholder}</span>
        <span className="select-chevron" aria-hidden="true" />
      </button>
      {open && (
        <ul id={listId} role="listbox" className="select-popup">
          {options.map((option, i) => {
            const isSelected = i === selectedIndex
            const classes = ['select-option']
            if (i === active) classes.push('is-active')
            if (isSelected) classes.push('is-selected')
            if (option.separated) classes.push('is-separated')
            return (
              <li
                key={option.value}
                id={`${listId}-${i}`}
                role="option"
                aria-selected={isSelected}
                className={classes.join(' ')}
                // mousedown, bukan click: tombol tidak kehilangan fokus sebelum pilihan tercatat
                onMouseDown={(e) => {
                  e.preventDefault()
                  choose(option)
                }}
                onMouseEnter={() => setActive(i)}
              >
                <span>{option.label}</span>
                {isSelected && (
                  <span className="select-check" aria-hidden="true">
                    ✓
                  </span>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}

/**
 * Select yang terhubung ke react-hook-form. Menerima id dan atribut aria dari FormField,
 * lalu meneruskannya ke tombol dropdown.
 */
export function ControlledSelect({ control, name, ...props }) {
  return (
    <Controller
      control={control}
      name={name}
      render={({ field }) => (
        <Select
          {...props}
          buttonRef={field.ref}
          value={field.value}
          onChange={field.onChange}
          onBlur={field.onBlur}
        />
      )}
    />
  )
}
