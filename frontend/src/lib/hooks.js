import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react'
import { getSession, subscribeSession } from '../api/client'

export function useSession(role) {
  const raw = useSyncExternalStore(subscribeSession, () => localStorage.getItem(`kkj.${role}`))
  return raw ? getSession(role) : null
}

// 데이터를 불러오고 로딩, 오류, 다시 불러오기를 함께 관리한다
export function useLoad(load, deps) {
  const [state, setState] = useState({ loading: true })
  const latest = useRef(0)
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const fn = useCallback(load, deps)
  const reload = useCallback(async () => {
    const id = ++latest.current
    setState((s) => ({ ...s, loading: true, error: null }))
    try {
      const data = await fn()
      if (id === latest.current) setState({ data, loading: false })
    } catch (error) {
      if (id === latest.current) setState({ error, loading: false })
    }
  }, [fn])
  useEffect(() => {
    reload()
    return () => {
      latest.current++
    }
  }, [reload])
  return { ...state, reload }
}
