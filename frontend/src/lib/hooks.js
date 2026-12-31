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
  const current = useRef(fn)
  // 작업이 끝난 뒤 불러도 시작할 때가 아니라 지금 화면의 조건으로 조회한다
  const reload = useCallback(async () => {
    const id = ++latest.current
    setState((s) => ({ ...s, loading: true, error: null }))
    try {
      const data = await current.current()
      if (id === latest.current) setState({ data, loading: false })
    } catch (error) {
      if (id === latest.current) setState({ error, loading: false })
    }
  }, [])
  useEffect(() => {
    current.current = fn
    reload()
    return () => {
      latest.current++
    }
  }, [fn, reload])
  return { ...state, reload }
}
