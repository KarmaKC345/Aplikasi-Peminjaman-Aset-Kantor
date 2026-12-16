import { useEffect, useRef } from 'react'

/**
 * Barcode Code 128 yang benar-benar mengodekan `value` dan bisa dipindai, seperti pada label inventaris.
 * Tanpa teks di bawahnya, karena kode aset sudah tertulis besar di atas barcode.
 * Library dimuat dinamis agar tidak membebani bundle utama; barcode hanya tampil di halaman login.
 */
export default function Barcode({ value, height = 26, moduleWidth = 2 }) {
  const svgRef = useRef(null)

  useEffect(() => {
    let active = true
    import('jsbarcode')
      .then(({ default: JsBarcode }) => {
        if (!active || !svgRef.current) return
        JsBarcode(svgRef.current, value, {
          format: 'CODE128',
          displayValue: false,
          margin: 0,
          height,
          width: moduleWidth,
          background: 'transparent',
          lineColor: '#1c2b2d',
        })
      })
      .catch((error) => console.warn('Barcode tidak dapat dibuat', error))
    return () => {
      active = false
    }
  }, [value, height, moduleWidth])

  return <svg ref={svgRef} className="barcode" role="img" aria-label={`Barcode ${value}`} />
}
