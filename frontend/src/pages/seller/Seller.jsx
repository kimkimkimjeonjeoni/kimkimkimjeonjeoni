import { useState } from 'react'
import { customerApi, sellerApi } from '../../api/client'
import { CouponDetail, CouponTable } from '../../components/CouponTable'
import { Btn, Confirm, Form, Loaded, Modal, Pager, Photo, Status, Table, Tabs, useToast } from '../../components/ui'
import { couponFields } from '../../lib/fields'
import { flatCategories, num, won } from '../../lib/format'
import { useLoad, useSession } from '../../lib/hooks'

const FILTER = [['', '전체'], ['PENDING', '승인 대기'], ['APPROVED', '승인'], ['REJECTED', '거절']]

export function SellerProducts() {
  const toast = useToast()
  const [query, setQuery] = useState({ status: '', page: 0 })
  const [open, setOpen] = useState(null) // { type, product }
  const products = useLoad(() => sellerApi.get('/seller/products', { size: 20, ...query }), [JSON.stringify(query)])
  const categories = useLoad(() => customerApi.get('/customer/categories'), [])
  // 상품은 소분류(3단계)에만 등록할 수 있다
  const options = flatCategories(categories.data).filter((c) => c.depth === 3).map((c) => [c.id, c.path])
  const nameOf = Object.fromEntries(flatCategories(categories.data).map((c) => [c.id, c.path]))

  const info = [
    { name: 'categoryId', label: '카테고리', type: 'select', asNumber: true, required: true, options },
    { name: 'name', label: '상품 이름', required: true, maxLength: 100 },
    { name: 'description', label: '설명', type: 'textarea' },
    { name: 'thumbnailUrl', label: '대표 이미지 주소', type: 'url', maxLength: 255, hint: '이미지 주소(https://...)를 넣어 주세요. 비워 두면 상품 첫 글자를 보여줘요.' },
  ]
  const price = { name: 'price', label: '가격', type: 'number', required: true, min: 0 }
  const stock = { name: 'stock', label: '재고', type: 'number', required: true, min: 0 }

  const save = (fn, message) => async (v) => {
    await fn(v)
    toast(message)
    products.reload()
  }
  const p = open?.product
  const forms = {
    create: ['상품 등록', [...info, price, stock], '등록하기', save((v) => sellerApi.post('/seller/products', v), '등록했어요. 관리자가 승인하면 판매가 시작돼요.')],
    edit: ['상품 정보 고치기', info, '저장하기', save((v) => sellerApi.patch(`/seller/products/${p.id}`, v), '저장했어요.')],
    price: ['가격 바꾸기', [price], '저장하기', save((v) => sellerApi.patch(`/seller/products/${p.id}/price`, v), '가격을 바꿨어요.')],
    stock: ['재고 바꾸기', [stock], '저장하기', save((v) => sellerApi.patch(`/seller/products/${p.id}/stock`, { ...v, currentStock: p.stock }), '재고를 바꿨어요.')],
  }
  const form = forms[open?.type]

  return (
    <div className="stack">
      <div className="row between"><h1>내 상품</h1><Btn onClick={() => setOpen({ type: 'create' })}>상품 등록</Btn></div>
      <Tabs options={FILTER} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={products} empty="해당하는 상품이 없어요. 브랜드를 만든 뒤 상품을 등록해 보세요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="id"
              columns={[
                ['', (r) => <Photo src={r.thumbnailUrl} name={r.name} thumb />],
                ['상품', (r) => <>{r.name}<br /><span className="small muted">{nameOf[r.categoryId]}</span></>],
                ['상태', (r) => <><Status value={r.status} />{r.rejectReason && <p className="small error">{r.rejectReason}</p>}</>],
                ['가격', (r) => won(r.price), 'num'],
                ['재고', (r) => num(r.stock), 'num'],
                ['좋아요', (r) => num(r.likeCount), 'num'],
                ['', (r) => (
                  <div className="row">
                    <Btn kind="plain mini" onClick={() => setOpen({ type: 'edit', product: r })}>고치기</Btn>
                    <Btn kind="plain mini" onClick={() => setOpen({ type: 'price', product: r })}>가격</Btn>
                    <Btn kind="plain mini" onClick={() => setOpen({ type: 'stock', product: r })}>재고</Btn>
                    <Btn kind="danger mini" onClick={() => setOpen({ type: 'remove', product: r })}>삭제</Btn>
                  </div>
                )],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {form && (
        <Modal title={form[0]} onClose={() => setOpen(null)}>
          <Form fields={form[1]} submit={form[2]} onClose={() => setOpen(null)} onSubmit={form[3]} initial={p} />
        </Modal>
      )}
      {open?.type === 'remove' && (
        <Confirm title="상품 삭제" action="삭제" danger onClose={() => setOpen(null)} onConfirm={async () => { await sellerApi.del(`/seller/products/${p.id}`); products.reload() }}>
          {p.name} 상품을 삭제할까요?
        </Confirm>
      )}
    </div>
  )
}

export function SellerBrand() {
  const { sellerId } = useSession('seller')
  const toast = useToast()
  const [open, setOpen] = useState(null)
  const saved = `kkj.brand.${sellerId}`
  // 내 브랜드를 조회하는 API가 없어서, 이 브라우저의 기록이나 등록한 상품에서 브랜드 번호를 찾는다
  const brand = useLoad(async () => {
    const id = localStorage.getItem(saved) || (await sellerApi.get('/seller/products', { size: 1 })).content[0]?.brandId
    if (!id) return null
    return customerApi.get(`/customer/brands/${id}`).catch((e) => {
      if (e.status === 404) return null
      throw e
    })
  }, [saved])

  const done = (b, message) => {
    localStorage.setItem(saved, b.brandId)
    toast(message)
    brand.reload()
  }

  return (
    <div className="stack narrow">
      <h1>브랜드</h1>
      <Loaded state={brand}>
        {(b) =>
          b ? (
            <section className="panel stack">
              <h2>{b.name}</h2>
              <div className="row"><Btn kind="danger" onClick={() => setOpen('remove')}>브랜드 삭제</Btn></div>
              {open === 'remove' && (
                <Confirm title="브랜드 삭제" action="삭제" danger onClose={() => setOpen(null)} onConfirm={async () => { await sellerApi.del(`/seller/brands/${b.brandId}`); brand.reload() }}>
                  {b.name} 브랜드를 삭제할까요? 나중에 복구할 수 있어요.
                </Confirm>
              )}
            </section>
          ) : (
            <>
              <p>상품을 등록하려면 브랜드가 필요해요. 셀러 한 명이 하나만 만들 수 있어요.</p>
              <Form submit="브랜드 만들기" fields={[{ name: 'name', label: '브랜드 이름', required: true, maxLength: 50 }]} onSubmit={async (v) => done(await sellerApi.post('/seller/brands', v), '브랜드를 만들었어요.')} />
              <div className="row"><Btn kind="plain" onClick={() => setOpen('restore')}>삭제한 브랜드 복구</Btn></div>
              {open === 'restore' && (
                <Confirm title="브랜드 복구" action="복구" onClose={() => setOpen(null)} onConfirm={async () => done(await sellerApi.patch('/seller/brands/restore'), '브랜드를 복구했어요.')}>
                  삭제했던 브랜드를 다시 사용할까요?
                </Confirm>
              )}
            </>
          )
        }
      </Loaded>
    </div>
  )
}

export function SellerCoupons() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState(null)
  const coupons = useLoad(() => sellerApi.get('/seller/coupons', { page }), [page])
  return (
    <div className="stack">
      <div className="row between"><h1>쿠폰</h1><Btn onClick={() => setOpen({ type: 'create' })}>쿠폰 만들기</Btn></div>
      <Loaded state={coupons} empty="아직 만든 쿠폰이 없어요.">
        {(d) => (
          <>
            <CouponTable
              rows={d.content}
              actions={(c) => (
                <>
                  <Btn kind="plain mini" onClick={() => setOpen({ type: 'detail', coupon: c })}>자세히</Btn>
                  {c.status === 'ACTIVE' && <Btn kind="danger mini" onClick={() => setOpen({ type: 'stop', coupon: c })}>발급 중지</Btn>}
                </>
              )}
            />
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      {open?.type === 'create' && (
        <Modal title="쿠폰 만들기" onClose={() => setOpen(null)}>
          <Form grid fields={couponFields} submit="만들기" onClose={() => setOpen(null)} onSubmit={async (v) => { await sellerApi.post('/seller/coupons', v); toast('쿠폰을 만들었어요.'); coupons.reload() }} />
        </Modal>
      )}
      {open?.type === 'detail' && <CouponDetail id={open.coupon.couponId} onClose={() => setOpen(null)} />}
      {open?.type === 'stop' && (
        <Confirm title="발급 중지" action="발급 중지" danger onClose={() => setOpen(null)} onConfirm={async () => { await sellerApi.patch(`/seller/coupons/${open.coupon.couponId}/status`, { status: 'STOPPED' }); coupons.reload() }}>
          {open.coupon.name} 쿠폰을 더 이상 발급하지 않을까요?
        </Confirm>
      )}
    </div>
  )
}
