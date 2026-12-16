/**
 * Kategori unik dari daftar aset, urut abjad, untuk saran di form aset. Ejaan yang muncul lebih dulu
 * dipakai bila ada beda huruf besar/kecil (backend juga menyeragamkannya saat menyimpan).
 */
export function distinctCategories(assets) {
  const byKey = new Map()
  for (const { category } of assets) {
    const key = category?.trim().toLowerCase()
    if (key && !byKey.has(key)) byKey.set(key, category.trim())
  }
  return [...byKey.values()].sort((a, b) => a.localeCompare(b, 'id'))
}
