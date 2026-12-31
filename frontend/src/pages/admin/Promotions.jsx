import { useState } from 'react'
import { adminApi } from '../../api/client'
import { CouponTable } from '../../components/CouponTable'
import { Btn, Confirm, Form, Loaded, Modal, Pager, Table, useToast } from '../../components/ui'
import { couponFields } from '../../lib/fields'
import { dateTime, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export function AdminCoupons() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState(null)
  const coupons = useLoad(() => adminApi.get('/admin/coupons', { page }), [page])
  const c = open?.coupon
  const finish = (message) => {
    toast(message)
    coupons.reload()
  }
  return (
    <div className="stack">
      <div className="row between"><h1>쿠폰</h1><Btn onClick={() => setOpen({ type: 'create' })}>쿠폰 만들기</Btn></div>
      <Loaded state={coupons} empty="아직 만든 쿠폰이 없어요.">
        {(d) => (
          <>
            <CouponTable
              rows={d.content}
              actions={(r) => (
                <>
                  <Btn kind="plain mini" onClick={() => setOpen({ type: 'edit', coupon: r })}>고치기</Btn>
                  {r.status === 'ACTIVE' && <Btn kind="danger mini" onClick={() => setOpen({ type: 'stop', coupon: r })}>발급 중지</Btn>}
                </>
              )}
            />
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      {open?.type === 'create' && (
        <Modal title="쿠폰 만들기" onClose={() => setOpen(null)}>
          <Form grid fields={couponFields} submit="만들기" onClose={() => setOpen(null)} onSubmit={async (v) => { await adminApi.post('/admin/coupons', v); finish('쿠폰을 만들었어요.') }} />
        </Modal>
      )}
      {open?.type === 'edit' && (
        <Modal title="쿠폰 고치기" onClose={() => setOpen(null)}>
          <p className="note">바꿀 항목만 채워 주세요. 빈칸은 그대로 유지돼요.</p>
          <Form
            grid
            fields={couponFields.filter((f) => f.type !== 'checkbox').map((f) => ({ ...f, required: false, emptyAs: undefined }))}
            initial={{ name: c.name, totalQuantity: c.totalQuantity }}
            submit="저장하기"
            onClose={() => setOpen(null)}
            onSubmit={async (v) => {
              const changed = Object.fromEntries(Object.entries(v).filter(([k, value]) => value !== null && value !== c[k]))
              await adminApi.patch(`/admin/coupons/${c.couponId}`, changed)
              finish('쿠폰을 고쳤어요.')
            }}
          />
        </Modal>
      )}
      {open?.type === 'stop' && (
        <Confirm title="발급 중지" action="발급 중지" danger onClose={() => setOpen(null)} onConfirm={async () => { await adminApi.patch(`/admin/coupons/${c.couponId}/status`, { status: 'STOPPED' }); coupons.reload() }}>
          {c.name} 쿠폰을 더 이상 발급하지 않을까요?
        </Confirm>
      )}
    </div>
  )
}

export function AdminCouponEvents() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState(false)
  const events = useLoad(() => adminApi.get('/admin/coupon-events', { page }), [page])
  const coupons = useLoad(() => adminApi.get('/admin/coupons', { size: 100 }), [])
  const fields = [
    { name: 'couponId', label: '쿠폰', type: 'select', asNumber: true, required: true, options: (coupons.data?.content || []).filter((c) => c.status === 'ACTIVE').map((c) => [c.couponId, c.name]), hint: '플랫폼 쿠폰만 고를 수 있어요' },
    { name: 'name', label: '이벤트 이름', required: true, maxLength: 50 },
    { name: 'openAt', label: '여는 시각', type: 'datetime-local', required: true, hint: '쿠폰 발급 기간 안이어야 해요' },
  ]
  return (
    <div className="stack">
      <div className="row between"><h1>선착순 쿠폰</h1><Btn onClick={() => setOpen(true)}>이벤트 만들기</Btn></div>
      <Loaded state={events} empty="아직 만든 이벤트가 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="couponEventId"
              columns={[
                ['이벤트', (e) => e.name],
                ['쿠폰', (e) => e.couponName],
                ['여는 시각', (e) => dateTime(e.openAt), 'date'],
                ['발급', (e) => `${num(e.issuedQuantity)} / ${num(e.totalQuantity)}`, 'num'],
              ]}
            />
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      {open && (
        <Modal title="선착순 쿠폰 만들기" onClose={() => setOpen(false)}>
          <Form fields={fields} submit="만들기" onClose={() => setOpen(false)} onSubmit={async (v) => { await adminApi.post('/admin/coupon-events', v); toast('이벤트를 만들었어요.'); events.reload() }} />
        </Modal>
      )}
    </div>
  )
}

const newRow = () => ({ key: crypto.randomUUID(), productId: '', salePrice: '', limitQuantity: '' })

export function AdminTimeSales() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState(null) // 'create' 또는 타임세일 번호
  const [rows, setRows] = useState([newRow()])
  const sales = useLoad(() => adminApi.get('/admin/time-sales', { page }), [page])
  const products = useLoad(() => adminApi.get('/admin/products', { status: 'APPROVED', size: 200 }), [])
  const list = products.data?.content || []
  const edit = (key, field, value) => setRows(rows.map((r) => (r.key === key ? { ...r, [field]: value } : r)))

  return (
    <div className="stack">
      <div className="row between">
        <h1>타임세일</h1>
        <Btn onClick={() => { setRows([newRow()]); setOpen('create') }}>타임세일 만들기</Btn>
      </div>
      <Loaded state={sales} empty="아직 만든 타임세일이 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="timeSaleId"
              columns={[
                ['이름', (s) => s.name || '이름 없음'],
                ['시작', (s) => dateTime(s.startAt), 'date'],
                ['종료', (s) => dateTime(s.endAt), 'date'],
                ['', (s) => <Btn kind="plain mini" onClick={() => setOpen(s.timeSaleId)}>상품 보기</Btn>],
              ]}
            />
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      {open === 'create' && (
        <Modal title="타임세일 만들기" onClose={() => setOpen(null)}>
          <Form
            fields={[
              { name: 'name', label: '이름', maxLength: 50 },
              { name: 'startAt', label: '시작', type: 'datetime-local', required: true },
              { name: 'endAt', label: '종료', type: 'datetime-local', required: true },
            ]}
            submit="만들기"
            onClose={() => setOpen(null)}
            onSubmit={async (v) => {
              await adminApi.post('/admin/time-sales', { ...v, products: rows.map((r) => ({ productId: Number(r.productId), salePrice: Number(r.salePrice), limitQuantity: Number(r.limitQuantity) })) })
              toast('타임세일을 만들었어요.')
              sales.reload()
            }}
          >
            <h3>세일 상품</h3>
            {rows.map((r) => (
              <div key={r.key} className="form-grid">
                <label className="field"><span>상품</span>
                  <select required value={r.productId} onChange={(e) => edit(r.key, 'productId', e.target.value)}>
                    <option value="">선택해 주세요</option>
                    {list.map((p) => <option key={p.id} value={p.id}>{p.name} ({won(p.price)})</option>)}
                  </select>
                </label>
                <label className="field"><span>세일 가격</span><input type="number" min="1" required value={r.salePrice} onChange={(e) => edit(r.key, 'salePrice', e.target.value)} /></label>
                <label className="field"><span>한정 수량</span><input type="number" min="1" required value={r.limitQuantity} onChange={(e) => edit(r.key, 'limitQuantity', e.target.value)} /></label>
                {rows.length > 1 && <Btn kind="plain" style={{ alignSelf: 'end' }} onClick={() => setRows(rows.filter((x) => x.key !== r.key))}>빼기</Btn>}
              </div>
            ))}
            <div className="row"><Btn kind="plain mini" onClick={() => setRows([...rows, newRow()])}>상품 추가</Btn></div>
          </Form>
        </Modal>
      )}
      {typeof open === 'number' && <SaleDetail id={open} products={list} onClose={() => setOpen(null)} />}
    </div>
  )
}

function SaleDetail({ id, products, onClose }) {
  const sale = useLoad(() => adminApi.get(`/admin/time-sales/${id}`), [id])
  const nameOf = Object.fromEntries(products.map((p) => [p.id, p.name]))
  return (
    <Modal title="타임세일 상품" onClose={onClose}>
      <Loaded state={sale}>
        {(s) => (
          <Table
            rows={s.products}
            rowKey="timeSaleProductId"
            columns={[
              ['상품', (p) => nameOf[p.productId] || `상품 ${p.productId}번`],
              ['세일 가격', (p) => won(p.salePrice), 'num'],
              ['판매', (p) => `${num(p.soldQuantity)} / ${num(p.limitQuantity)}`, 'num'],
            ]}
          />
        )}
      </Loaded>
    </Modal>
  )
}
