import { useState } from 'react'
import { adminApi } from '../../api/client'
import { Btn, Confirm, Form, Loaded, Modal, Pager, Photo, Status, Table, Tabs, useAction, useToast } from '../../components/ui'
import { flatCategories, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

const reason = { name: 'reason', label: '사유', type: 'textarea', required: true, maxLength: 255 }

export function AdminSellers() {
  const toast = useToast()
  const [run, busy] = useAction()
  const [query, setQuery] = useState({ status: 'PENDING', page: 0 })
  const [open, setOpen] = useState(null) // { action, seller }
  const sellers = useLoad(() => adminApi.get('/admin/sellers/applications', query), [JSON.stringify(query)])
  const act = async (fn, message) => (await run(fn, message)) && sellers.reload()
  return (
    <div className="stack">
      <h1>셀러 심사</h1>
      <Tabs options={[['PENDING', '승인 대기'], ['APPROVED', '승인'], ['REJECTED', '거절'], ['SUSPENDED', '정지']]} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={sellers} empty="해당하는 셀러가 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="sellerId"
              columns={[
                ['대표자', (s) => <>{s.ownerName}<br /><span className="small muted">{s.loginId}</span></>],
                ['연락처', (s) => <>{s.ownerPhone}<br /><span className="small muted">{s.email}</span></>],
                ['사업장 주소', (s) => s.businessAddress],
                ['상태', (s) => <><Status value={s.status} />{s.rejectReason && <p className="small error">{s.rejectReason}</p>}</>],
                ['', (s) => (
                  <div className="row">
                    {s.status === 'PENDING' && <>
                      <Btn kind="mini" disabled={busy} onClick={() => act(() => adminApi.post(`/admin/sellers/${s.sellerId}/approve`), '셀러를 승인했어요.')}>승인</Btn>
                      <Btn kind="danger mini" onClick={() => setOpen({ action: 'reject', title: '셀러 거절', done: '셀러를 거절했어요.', seller: s })}>거절</Btn>
                    </>}
                    {s.status === 'APPROVED' && <Btn kind="danger mini" onClick={() => setOpen({ action: 'suspend', title: '셀러 정지', done: '셀러를 정지했어요.', seller: s })}>정지</Btn>}
                    {s.status === 'SUSPENDED' && <Btn kind="mini" disabled={busy} onClick={() => act(() => adminApi.del(`/admin/sellers/${s.sellerId}/suspend`), '정지를 풀었어요.')}>정지 해제</Btn>}
                  </div>
                )],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {open && (
        <Modal title={open.title} onClose={() => setOpen(null)}>
          <p>{open.seller.ownerName}님에게 적용할 사유를 적어 주세요.</p>
          <Form fields={[reason]} submit={open.title} onClose={() => setOpen(null)} onSubmit={async (v) => { await adminApi.post(`/admin/sellers/${open.seller.sellerId}/${open.action}`, v); toast(open.done); sellers.reload() }} />
        </Modal>
      )}
    </div>
  )
}

export function AdminProducts() {
  const toast = useToast()
  const [run, busy] = useAction()
  const [query, setQuery] = useState({ status: 'PENDING', page: 0 })
  const [rejecting, setRejecting] = useState(null)
  const products = useLoad(() => adminApi.get('/admin/products', { size: 20, ...query }), [JSON.stringify(query)])
  return (
    <div className="stack">
      <h1>상품 심사</h1>
      <Tabs options={[['PENDING', '승인 대기'], ['APPROVED', '승인'], ['REJECTED', '거절']]} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={products} empty="해당하는 상품이 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="id"
              columns={[
                ['', (p) => <Photo src={p.thumbnailUrl} name={p.name} thumb />],
                ['번호', (p) => p.id],
                ['상품', (p) => <>{p.name}<p className="small muted pre">{p.description}</p></>],
                ['상태', (p) => <><Status value={p.status} />{p.rejectReason && <p className="small error">{p.rejectReason}</p>}</>],
                ['가격', (p) => won(p.price), 'num'],
                ['재고', (p) => num(p.stock), 'num'],
                ['', (p) => p.status === 'PENDING' && (
                  <div className="row">
                    <Btn kind="mini" disabled={busy} onClick={async () => { await run(() => adminApi.patch(`/admin/products/${p.id}/approve`, { contentVersion: p.contentVersion }), '상품을 승인했어요.'); products.reload() }}>승인</Btn>
                    <Btn kind="danger mini" onClick={() => setRejecting(p)}>거절</Btn>
                  </div>
                )],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {rejecting && (
        <Modal title="상품 거절" onClose={() => setRejecting(null)}>
          <p>{rejecting.name} 상품을 거절하는 사유를 적어 주세요. 셀러에게 보여요.</p>
          <Form fields={[reason]} submit="상품 거절" onClose={() => setRejecting(null)} onSubmit={async (v) => { await adminApi.patch(`/admin/products/${rejecting.id}/reject`, { ...v, contentVersion: rejecting.contentVersion }); toast('상품을 거절했어요.'); products.reload() }} />
        </Modal>
      )}
    </div>
  )
}

export function AdminCategories() {
  const toast = useToast()
  const [open, setOpen] = useState(null)
  const tree = useLoad(() => adminApi.get('/customer/categories'), [])
  const all = flatCategories(tree.data)
  const name = { name: 'name', label: '이름', required: true, maxLength: 50 }
  const order = { name: 'sortOrder', label: '순서', type: 'number', required: true, min: 0, hint: '작은 숫자가 먼저 보여요' }
  const parent = { name: 'parentId', label: '상위 카테고리', type: 'select', asNumber: true, options: all.filter((c) => c.depth < 3).map((c) => [c.id, c.path]), hint: '3단계까지 만들 수 있고, 상품은 3단계에만 등록돼요' }
  const c = open?.category
  const save = async (fn) => {
    await fn()
    toast('저장했어요.')
    tree.reload()
  }
  return (
    <div className="stack">
      <div className="row between"><h1>카테고리</h1><Btn onClick={() => setOpen({ type: 'create' })}>카테고리 만들기</Btn></div>
      <Loaded state={tree} empty="아직 카테고리가 없어요. 카테고리가 있어야 셀러가 상품을 등록할 수 있어요.">
        {() => (
          <Table
            rows={all}
            rowKey="id"
            columns={[
              ['이름', (r) => <span style={{ paddingLeft: (r.depth - all[0].depth) * 24 }}>{r.name}</span>],
              ['', (r) => (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Btn kind="plain mini" onClick={() => setOpen({ type: 'edit', category: r })}>고치기</Btn>
                  <Btn kind="danger mini" onClick={() => setOpen({ type: 'remove', category: r })}>삭제</Btn>
                </div>
              )],
            ]}
          />
        )}
      </Loaded>
      {open?.type === 'create' && (
        <Modal title="카테고리 만들기" onClose={() => setOpen(null)}>
          <Form fields={[name, parent, order]} initial={{ sortOrder: 0 }} submit="만들기" onClose={() => setOpen(null)} onSubmit={(v) => save(() => adminApi.post('/admin/categories', v))} />
        </Modal>
      )}
      {open?.type === 'edit' && (
        <Modal title="카테고리 고치기" onClose={() => setOpen(null)}>
          <Form fields={[name, order]} initial={c} submit="저장하기" onClose={() => setOpen(null)} onSubmit={(v) => save(() => adminApi.patch(`/admin/categories/${c.id}`, v))} />
        </Modal>
      )}
      {open?.type === 'remove' && (
        <Confirm title="카테고리 삭제" action="삭제" danger onClose={() => setOpen(null)} onConfirm={async () => { await adminApi.del(`/admin/categories/${c.id}`); tree.reload() }}>
          {c.name} 카테고리를 삭제할까요?
        </Confirm>
      )}
    </div>
  )
}
