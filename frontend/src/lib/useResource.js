import { useCallback, useEffect, useRef, useState } from 'react'
import { parseApiError } from '../api/client'

/**
 * Memuat data dari `fetcher` saat mount, dengan status loading/galat dan fungsi `reload`.
 * `fetcher` harus stabil (fungsi modul, atau dibungkus useCallback) agar tidak memuat ulang terus-menerus.
 * Bila beberapa pemuatan tumpang-tindih, hanya respons dari permintaan terakhir yang dipakai.
 */
export function useResource(fetcher) {
  // State awal sudah "loading", jadi pemuatan pertama tidak perlu men-set state secara sinkron.
  const [state, setState] = useState({ data: [], loading: true, error: null })
  const latestRequest = useRef(0)

  /** `stillWanted` memberi pemanggil cara tambahan untuk membatalkan, misalnya saat unmount. */
  const run = useCallback(
    (stillWanted = () => true) => {
      const requestId = ++latestRequest.current
      const apply = () => requestId === latestRequest.current && stillWanted()
      return fetcher().then(
        (data) => apply() && setState({ data, loading: false, error: null }),
        (error) => apply() && setState((s) => ({ ...s, loading: false, error: parseApiError(error).message })),
      )
    },
    [fetcher],
  )

  useEffect(() => {
    let mounted = true
    run(() => mounted)
    return () => {
      mounted = false
    }
  }, [run])

  const reload = useCallback(() => {
    setState((s) => ({ ...s, loading: true, error: null }))
    return run()
  }, [run])

  return { ...state, reload }
}
