import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { statusOf, won } from '../lib/format'

const ToastContext = createContext(() => {})
export const useToast = () => useContext(ToastContext)

export function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const timer = useRef()
  const show = useCallback((message, bad = false) => {
    clearTimeout(timer.current)
    setToast({ message, bad, id: Date.now() })
    timer.current = setTimeout(() => setToast(null), 3500)
  }, [])
  return (
    <ToastContext.Provider value={show}>
      {children}
      <div aria-live="polite">
        {toast && (
          // popover로 띄워야 대화창(dialog) 위에 보인다
          <div key={toast.id} popover="manual" ref={(el) => el?.showPopover?.()} className={`toast ${toast.bad ? 'bad' : ''}`}>
            {toast.message}
          </div>
        )}
      </div>
    </ToastContext.Provider>
  )
}

// 버튼 동작을 실행하고 결과를 알림으로 보여준다
export function useAction() {
  const toast = useToast()
  const [busy, setBusy] = useState(false)
  const run = async (fn, done) => {
    setBusy(true)
    try {
      const result = await fn()
      if (done) toast(done)
      return result ?? true
    } catch (e) {
      toast(Object.values(e.fields || {})[0] || e.message, true)
      return false
    } finally {
      setBusy(false)
    }
  }
  return [run, busy]
}

// 요청이 끝났을 때 이 창이 아직 떠 있는지 확인한다 (요청 중에 창을 닫을 수 있다)
function useMounted() {
  const mounted = useRef(false)
  useEffect(() => {
    mounted.current = true
    return () => {
      mounted.current = false
    }
  }, [])
  return mounted
}

export const Btn = ({ kind = '', className = '', ...props }) => (
  <button type="button" className={`btn ${kind} ${className}`} {...props} />
)

export function Status({ value, label }) {
  const [name, tone = ''] = statusOf(value)
  return <span className={`status ${tone}`}>{label || name}</span>
}

export const Price = ({ value, big }) => <span className={`tag ${big ? 'big' : ''}`}>{won(value)}</span>

// 타임세일 배지: 정가 대비 할인율 (내림: 실제보다 크게 보이지 않도록, 100을 먼저 곱해 소수 오차를 막는다)
export const TimeSaleBadge = ({ regular, sale }) => (
  <span className="time-sale-badge">타임세일 {Math.floor(((regular - sale) * 100) / regular)}%</span>
)

export function Photo({ src, name = '', thumb }) {
  const [broken, setBroken] = useState(false)
  useEffect(() => setBroken(false), [src])
  return (
    <div className={`photo ${thumb ? 'thumb' : ''}`}>
      {src && !broken ? (
        <img src={src} alt="" loading="lazy" onError={() => setBroken(true)} />
      ) : (
        <span aria-hidden="true">{name.trim().slice(0, 1) || '?'}</span>
      )}
    </div>
  )
}

export const Empty = ({ children, action }) => (
  <div className="empty">
    <p>{children}</p>
    {action}
  </div>
)

// 로딩, 오류, 빈 목록 처리를 한곳에 모은다
export function Loaded({ state, empty, children }) {
  const { data, error, loading, reload } = state
  if (error) {
    return <Empty action={<Btn kind="plain" onClick={reload}>다시 불러오기</Btn>}>{error.message}</Empty>
  }
  if (loading && data === undefined) return <p className="muted" role="status">불러오는 중이에요.</p>
  const list = Array.isArray(data) ? data : data?.content
  if (empty && list && list.length === 0) return <Empty>{empty}</Empty>
  return children(data)
}

export function Pager({ data, onPage }) {
  const page = data?.currentPage ?? data?.number ?? data?.page?.number ?? 0
  const total = data?.totalPages ?? data?.page?.totalPages ?? 0
  if (total <= 1) return null
  return (
    <nav className="pager" aria-label="페이지 이동">
      <Btn kind="plain mini" disabled={page === 0} onClick={() => onPage(page - 1)}>이전</Btn>
      <span>{page + 1} / {total}</span>
      <Btn kind="plain mini" disabled={page + 1 >= total} onClick={() => onPage(page + 1)}>다음</Btn>
    </nav>
  )
}

export const Tabs = ({ options, value, onChange }) => (
  <div className="tabs">
    {options.map(([v, label]) => (
      <button key={v} type="button" className={v === value ? 'on' : ''} aria-pressed={v === value} onClick={() => onChange(v)}>
        {label}
      </button>
    ))}
  </div>
)

// columns: [제목, 행 → 내용, 클래스]
export const Table = ({ rows, columns, rowKey }) => (
  <div className="table-wrap">
    <table>
      <thead>
        <tr>{columns.map(([title, , cls], i) => <th key={i} className={cls}>{title}</th>)}</tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row[rowKey]}>{columns.map(([, cell, cls], i) => <td key={i} className={cls}>{cell(row)}</td>)}</tr>
        ))}
      </tbody>
    </table>
  </div>
)

export function Modal({ title, onClose, children }) {
  const ref = useRef()
  useEffect(() => {
    const el = ref.current
    if (!el.open) el.showModal()
  }, [])
  return (
    <dialog ref={ref} aria-label={title} onClose={(e) => e.target === ref.current && onClose()}>
      <div className="stack">
        <div className="row between">
          <h2>{title}</h2>
          <Btn kind="plain mini" onClick={onClose}>닫기</Btn>
        </div>
        {children}
      </div>
    </dialog>
  )
}

/*
 * 입력 칸 목록으로 폼을 만든다.
 * field: { name, label, type, options, required, hint, ...input 속성 }
 * 서버가 알려준 칸별 오류는 해당 칸 아래에 보여준다. 요청 중에 창을 닫았으면 알림으로 보여준다.
 * onClose: 저장에 성공하면 부른다. 이 폼이 아직 떠 있을 때만 불러서, 그사이 새로 연 창은 닫지 않는다.
 *          onSubmit이 false를 돌려주면 닫지 않는다.
 */
export function Form({ fields, initial = {}, submit, onSubmit, onClose, grid, children }) {
  const [values, setValues] = useState(() =>
    Object.fromEntries(fields.map((f) => [f.name, initial[f.name] ?? (f.type === 'checkbox' ? false : '')])),
  )
  const toast = useToast()
  const mounted = useMounted()
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const set = (name, value) => setValues((v) => ({ ...v, [name]: value }))

  const handle = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    const body = {}
    for (const f of fields) {
      const v = values[f.name]
      if (f.type === 'checkbox') body[f.name] = v
      else if (v === '') body[f.name] = f.emptyAs === undefined ? null : f.emptyAs
      else body[f.name] = f.type === 'number' || f.asNumber ? Number(v) : v
    }
    try {
      const result = await onSubmit(body)
      if (result !== false && mounted.current) onClose?.()
    } catch (err) {
      if (mounted.current) setError(err)
      else toast(`${submit} 실패: ${Object.values(err.fields || {})[0] || err.message}`, true)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="stack" onSubmit={handle}>
      <div className={grid ? 'form-grid' : 'stack'}>
        {fields.map(({ name, label, type = 'text', options, hint, asNumber, emptyAs, ...rest }) => {
          const common = { name, value: values[name], onChange: (e) => set(name, e.target.value), ...rest }
          if (type === 'checkbox') {
            return (
              <label key={name} className="check">
                <input type="checkbox" checked={values[name]} onChange={(e) => set(name, e.target.checked)} />
                {label}
              </label>
            )
          }
          return (
            <label key={name} className="field">
              <span>{label}{rest.required ? '' : ' (선택)'}</span>
              {type === 'select' ? (
                <select {...common}>
                  <option value="">선택해 주세요</option>
                  {options.map(([v, text]) => <option key={v} value={v}>{text}</option>)}
                </select>
              ) : type === 'textarea' ? (
                <textarea {...common} />
              ) : (
                <input type={type} {...common} />
              )}
              {hint && <small className="muted">{hint}</small>}
              {error?.fields?.[name] && <small className="error">{error.fields[name]}</small>}
            </label>
          )
        })}
      </div>
      {children}
      {error && <p className="error" role="alert">{error.message}</p>}
      <button className="btn" disabled={busy}>{busy ? '처리 중이에요' : submit}</button>
    </form>
  )
}

export function Confirm({ title, children, action, danger, onConfirm, onClose }) {
  const [run, busy] = useAction()
  const mounted = useMounted()
  return (
    <Modal title={title} onClose={onClose}>
      <p>{children}</p>
      <div className="row">
        <Btn kind={danger ? 'danger' : ''} disabled={busy} onClick={async () => (await run(onConfirm)) && mounted.current && onClose()}>{action}</Btn>
        <Btn kind="plain" onClick={onClose}>취소</Btn>
      </div>
    </Modal>
  )
}
