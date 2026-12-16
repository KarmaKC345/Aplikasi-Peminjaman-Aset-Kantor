/** Field pencarian dengan ikon dan tombol hapus. */
export default function SearchField({ value, onChange, placeholder, label }) {
  return (
    <div className="search-field">
      <span className="search-icon" aria-hidden="true" />
      <input
        type="search"
        aria-label={label}
        placeholder={placeholder}
        value={value}
        maxLength={100}
        onChange={(e) => onChange(e.target.value)}
      />
      {value && (
        <button type="button" className="search-clear" aria-label="Hapus pencarian" onClick={() => onChange('')}>
          ×
        </button>
      )}
    </div>
  )
}
