import { useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Empty, Form, Loaded, Photo, useToast } from '../../components/ui'
import { phone } from '../../lib/fields'
import { discount, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { completePath, requestPayment } from '../../lib/payment'

export default function Checkout() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const toast = useToast()
  const cartItemIds = (params.get('items') || '').split(',').filter(Boolean).map(Number)
  const [platform, setPlatform] = useState(null)
  const [seller, setSeller] = useState({}) // 장바구니 상품 번호 → 쿠폰 번호
  const attempt = useRef({}) // 같은 내용으로 다시 누르면 같은 키를 써서 중복 주문을 막는다

  const selection = {
    cartItemIds,
    platformCouponId: platform,
    sellerCoupons: Object.entries(seller).map(([cartItemId, customerCouponId]) => ({ cartItemId: Number(cartItemId), customerCouponId })),
  }
  const coupons = useLoad(() => customerApi.get('/customer/user-coupons/available'), [])
  const [applied, setApplied] = useState(selection)
  const preview = useLoad(() => (cartItemIds.length ? customerApi.post('/customer/orders/preview', applied) : null), [JSON.stringify(applied), params.get('items')])

  if (cartItemIds.length === 0) return <Empty action={<Link className="btn" to="/cart">장바구니로 가기</Link>}>주문할 상품을 먼저 골라 주세요.</Empty>

  const options = (coupons.data || []).map((c) => <option key={c.customerCouponId} value={c.customerCouponId}>{c.couponName}, {discount(c)}</option>)
  const pickSeller = (id, value) => {
    const next = { ...seller }
    if (value) next[id] = Number(value)
    else delete next[id]
    setSeller(next)
  }
  const clearCoupons = () => {
    setPlatform(null)
    setSeller({})
    setApplied({ cartItemIds, platformCouponId: null, sellerCoupons: [] })
  }

  const goComplete = ({ orderId, portonePaymentId }) =>
    navigate(`${completePath(orderId)}&paymentId=${encodeURIComponent(portonePaymentId)}`, { replace: true })

  const order = async (delivery) => {
    const body = { ...applied, expectedPaymentAmount: preview.data.paymentAmount, ...delivery }
    const content = JSON.stringify(body)
    if (attempt.current.content !== content) attempt.current = { content, id: crypto.randomUUID() }
    const create = () => customerApi.post('/customer/orders', body, { 'Idempotency-Key': attempt.current.id })
    let created
    try {
      created = await create().catch(async (e) => {
        // 같은 키로 만든 주문이 이미 결제됐거나 취소된 경우(ORDER-018), 그 주문의 상태를 보고 정한다
        const previous = attempt.current.order
        if (e.code !== 'ORDER-018' || !previous) throw e
        const { status } = await customerApi.get(`/customer/orders/${previous.orderId}`)
        if (status === 'PAID' || status === 'COMPLETED') {
          goComplete(previous)
          return null
        }
        if (status !== 'CANCELLED') throw e
        attempt.current = { content, id: crypto.randomUUID() }
        return create()
      })
    } catch (e) {
      if (e.status === 409) preview.reload()
      throw e
    }
    if (!created) return
    attempt.current.order = created

    // 결제창을 닫거나 실패해도 주문은 결제 대기로 남는다.
    // 같은 내용으로 다시 누르면 같은 키로 같은 주문을 돌려받아 같은 결제를 다시 시도한다
    const result = await requestPayment(created, {
      fullName: delivery.receiverName || preview.data.delivery?.receiverName,
      phoneNumber: (delivery.receiverPhone || preview.data.delivery?.receiverPhone || '').replaceAll('-', ''),
      email: preview.data.email,
    })
    if (result?.code) {
      toast('결제가 완료되지 않았어요.')
      throw new Error(result.message || '결제를 완료하지 못했어요. 다시 시도해 주세요.')
    }
    goComplete(created)
  }

  const dirty = JSON.stringify(selection) !== JSON.stringify(applied)

  return (
    <div className="stack">
      <h1>주문서</h1>
      {preview.error && applied.platformCouponId === null && applied.sellerCoupons.length === 0 ? (
        <Empty action={<Link className="btn" to="/cart">장바구니로 가기</Link>}>{preview.error.message}</Empty>
      ) : preview.error ? (
        <Empty action={<Btn onClick={clearCoupons}>쿠폰 없이 계산하기</Btn>}>{preview.error.message}</Empty>
      ) : (
        <Loaded state={preview}>
          {(p) => (
            <div className="two">
              <div className="stack-l">
                <section>
                  <h2>주문 상품</h2>
                  {p.items.map((i) => (
                    <div key={i.cartItemId} className="line">
                      <Photo src={i.product.thumbnailUrl} name={i.product.productName} thumb />
                      <div className="grow">
                        <p className="small muted">{i.product.brandName}</p>
                        <p>{i.product.productName}</p>
                        <p>{won(i.productAmount)} <span className="muted">({i.quantity}개)</span></p>
                      </div>
                      {options.length > 0 && (
                        <label className="field">
                          <span>브랜드 쿠폰</span>
                          <select value={seller[i.cartItemId] || ''} onChange={(e) => pickSeller(i.cartItemId, e.target.value)}>
                            <option value="">사용 안 함</option>
                            {options}
                          </select>
                        </label>
                      )}
                    </div>
                  ))}
                </section>
                {options.length > 0 && (
                  <section className="stack">
                    <h2>플랫폼 쿠폰</h2>
                    <div className="row">
                      <label className="field">
                        <span>주문 전체에 쓰는 쿠폰</span>
                        <select value={platform || ''} onChange={(e) => setPlatform(e.target.value ? Number(e.target.value) : null)}>
                          <option value="">사용 안 함</option>
                          {options}
                        </select>
                      </label>
                      <Btn kind="plain" disabled={!dirty} onClick={() => setApplied(selection)} style={{ alignSelf: 'end' }}>쿠폰 적용</Btn>
                    </div>
                    {dirty && <p className="note">고른 쿠폰을 적용해야 할인 금액이 바뀌어요.</p>}
                  </section>
                )}
                <section className="stack">
                  <h2>배송지</h2>
                  <Form
                    submit={`${won(p.paymentAmount)} 주문하기`}
                    initial={{ receiverName: p.delivery?.receiverName, receiverPhone: p.delivery?.receiverPhone, deliveryAddress: p.delivery?.deliveryAddress }}
                    fields={[
                      { name: 'receiverName', label: '받는 분', required: true, maxLength: 50 },
                      phone('receiverPhone', '받는 분 전화번호'),
                      { name: 'deliveryAddress', label: '주소', required: true, maxLength: 255 },
                      { name: 'deliveryRequest', label: '배송 요청 사항', maxLength: 255 },
                    ]}
                    onSubmit={order}
                  />
                </section>
              </div>
              <aside className="panel">
                <Amounts data={p} />
              </aside>
            </div>
          )}
        </Loaded>
      )}
    </div>
  )
}

export const Amounts = ({ data }) => (
  <dl className="sums">
    <dt>상품 금액</dt><dd>{won(data.totalProductAmount)}</dd>
    <dt>브랜드 쿠폰</dt><dd>−{won(data.totalSellerDiscountAmount)}</dd>
    <dt>플랫폼 쿠폰</dt><dd>−{won(data.totalPlatformDiscountAmount)}</dd>
    <dt>배송비</dt><dd>{won(data.deliveryFee)}</dd>
    <dt className="total">결제 금액</dt><dd className="total">{won(data.paymentAmount)}</dd>
  </dl>
)
