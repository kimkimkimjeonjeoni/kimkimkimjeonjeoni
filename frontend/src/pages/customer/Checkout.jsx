import { useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Empty, Form, Loaded, Photo, useAction, useToast } from '../../components/ui'
import { phone } from '../../lib/fields'
import { won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { completePath, requestPayment } from '../../lib/payment'

export default function Checkout() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const toast = useToast()
  const cartItemIds = (params.get('items') || '').split(',').filter(Boolean).map(Number)
  const attempt = useRef({}) // 같은 내용으로 다시 누르면 같은 키를 써서 중복 주문을 막는다
  const [editingDelivery, setEditingDelivery] = useState(false) // 기본 배송지 대신 다른 곳으로 받기
  const [deliveryRequest, setDeliveryRequest] = useState('') // 배송지를 바꿔 폼이 새로 만들어져도 적어 둔 요청 사항을 유지한다

  // 주문서에서 고른 쿠폰 (장바구니에 저장된 셀러 쿠폰은 서버가 기본으로 적용하고, 여기서 고르면 덮어쓴다)
  const [applied, setApplied] = useState({ cartItemIds, platformCouponId: null, sellerCoupons: [] })
  const [run, busy] = useAction()
  const preview = useLoad(() => (cartItemIds.length ? customerApi.post('/customer/orders/preview', applied) : null), [JSON.stringify(applied), params.get('items')])

  if (cartItemIds.length === 0) {
    return <Empty action={<Link className="btn" to="/cart">장바구니로 가기</Link>}>주문할 상품을 먼저 골라 주세요.</Empty>
  }

  // ================================ 쿠폰 ================================

  // 쿠폰을 고르면 바로 다시 계산한다. 계산이 안 되는 조합이면 이유를 알리고 그대로 둔다
  const changeCoupons = (next) =>
    run(async () => {
      await customerApi.post('/customer/orders/preview', next)
      setApplied(next)
    })
  const pickSeller = (cartItemId, value) =>
    changeCoupons({
      ...applied,
      sellerCoupons: [
        ...applied.sellerCoupons.filter((c) => c.cartItemId !== cartItemId),
        { cartItemId, customerCouponId: value ? Number(value) : null }, // null = 이 상품 쿠폰 해제
      ],
    })
  const pickPlatform = (value) => changeCoupons({ ...applied, platformCouponId: value ? Number(value) : null })

  // 쿠폰을 모두 해제한다. 상품마다 null 을 보내야 장바구니에 저장된 셀러 쿠폰도 다시 적용되지 않는다
  const clearCoupons = () =>
    setApplied({
      cartItemIds,
      platformCouponId: null,
      sellerCoupons: cartItemIds.map((cartItemId) => ({ cartItemId, customerCouponId: null })),
    })

  // 모든 쿠폰을 해제한 상태인지 (상품마다 null 을 보냈을 때만, 빈 목록은 "저장된 쿠폰 그대로"라서 아님)
  const couponsCleared =
    applied.platformCouponId === null &&
    applied.sellerCoupons.length === cartItemIds.length &&
    applied.sellerCoupons.every((c) => c.customerCouponId === null)

  // ================================ 주문 · 결제 ================================

  const goComplete = ({ orderId, portonePaymentId }) =>
    navigate(`${completePath(orderId)}&paymentId=${encodeURIComponent(portonePaymentId)}`, { replace: true })

  const order = async (delivery) => {
    // 화면에 보여 준 기본 배송지를 그대로 보낸다 (직접 입력했으면 입력한 값이 우선)
    const { receiverName, receiverPhone, deliveryAddress } = preview.data.delivery
    const body = { ...applied, expectedPaymentAmount: preview.data.paymentAmount, receiverName, receiverPhone, deliveryAddress, ...delivery }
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
      if (e.status === 409) preview.reload() // 가격·재고·타임세일이 바뀌었으면 주문서를 다시 계산
      throw e
    }
    if (!created) return
    attempt.current.order = created

    // 결제창을 닫거나 실패해도 주문은 결제 대기로 남는다.
    // 같은 내용으로 다시 누르면 같은 키로 같은 주문을 돌려받아 같은 결제를 다시 시도한다
    const result = await requestPayment(created, {
      fullName: body.receiverName,
      phoneNumber: (body.receiverPhone || '').replaceAll('-', ''),
      email: preview.data.email,
    })
    if (result?.code) {
      toast('결제가 완료되지 않았어요.')
      throw new Error(result.message || '결제를 완료하지 못했어요. 다시 시도해 주세요.')
    }
    goComplete(created)
  }

  // ================================ 화면 ================================

  return (
    <div className="stack">
      <h1>주문서</h1>
      {preview.error && couponsCleared ? (
        // 쿠폰을 모두 빼도 안 되면 상품 문제 (재고, 판매 중지)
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
                    <OrderLine key={i.cartItemId} item={i} busy={busy} onPickCoupon={(v) => pickSeller(i.cartItemId, v)} />
                  ))}
                </section>
                <section className="stack">
                  <div className="row between">
                    <h2>할인</h2>
                    {(p.platformCouponId || p.items.some((i) => i.sellerCouponId)) && (
                      <Btn kind="plain mini" disabled={busy} onClick={clearCoupons}>쿠폰 모두 해제</Btn>
                    )}
                  </div>
                  <div className="field">
                    <span>플랫폼 쿠폰 (주문 전체)</span>
                    {p.platformCouponOptions.length > 0 ? (
                      <CouponSelect label="플랫폼 쿠폰" value={p.platformCouponId} options={p.platformCouponOptions} disabled={busy} onChange={pickPlatform} />
                    ) : (
                      <p className="small muted">쓸 수 있는 플랫폼 쿠폰이 없어요. <Link to="/coupons">쿠폰 받으러 가기</Link></p>
                    )}
                  </div>
                  <p className="small muted">브랜드 쿠폰은 상품마다 고를 수 있어요. 쓸 수 없는 쿠폰은 이유와 함께 흐리게 보여요.</p>
                </section>
                <section className="stack">
                  <div className="row between">
                    <h2>배송지</h2>
                    {hasDefault(p.delivery) && (
                      <Btn kind="plain mini" onClick={() => setEditingDelivery(!editingDelivery)}>
                        {editingDelivery ? '기본 배송지로' : '변경'}
                      </Btn>
                    )}
                  </div>
                  {/* 기본 배송지: 주문할 때 여기 보이는 값을 그대로 보낸다 */}
                  {!editingDelivery && hasDefault(p.delivery) && (
                    <dl className="facts panel">
                      <dt>받는 분</dt><dd>{p.delivery.receiverName}</dd>
                      <dt>전화번호</dt><dd>{p.delivery.receiverPhone}</dd>
                      <dt>주소</dt><dd>{p.delivery.deliveryAddress}</dd>
                    </dl>
                  )}
                  <div onChange={(e) => e.target.name === requestField.name && setDeliveryRequest(e.target.value)}>
                    <Form
                      key={editingDelivery || !hasDefault(p.delivery) ? 'edit' : 'default'}
                      submit={`${won(p.paymentAmount)} 주문하기`}
                      initial={{ ...p.delivery, deliveryRequest }}
                      fields={editingDelivery || !hasDefault(p.delivery) ? [...addressFields, requestField] : [requestField]}
                      onSubmit={order}
                    />
                  </div>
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

// 주문 상품 한 줄: 상품 정보, 가격(타임세일이면 할인율·할인가·정가), 브랜드 쿠폰 선택
function OrderLine({ item, busy, onPickCoupon }) {
  return (
    <div className="line">
      <Photo src={item.product.thumbnailUrl} name={item.product.productName} thumb />
      <div className="grow">
        <p className="small muted">{item.product.brandName}</p>
        <p>
          <Link to={`/products/${item.product.productId}`}>{item.product.productName}</Link>{' '}
          <span className="count">· {item.quantity}개</span>
        </p>
        <div className="price-row">
          {item.timeSale ? (
            <>
              <s className="was">{won(item.regularAmount)}</s>
              <span className="tag left">{won(item.productAmount)}</span>
              <span className="time-sale-badge">타임세일 {discountRate(item)}%</span>
            </>
          ) : (
            <span className="price">{won(item.productAmount)}</span>
          )}
        </div>
      </div>
      {item.sellerCouponOptions.length > 0 && (
        <label className="field">
          <span>브랜드 쿠폰</span>
          <CouponSelect value={item.sellerCouponId} options={item.sellerCouponOptions} disabled={busy} onChange={onPickCoupon} />
        </label>
      )}
    </div>
  )
}

// 정가 대비 할인율 (내림: 실제보다 크게 보이지 않도록, 100을 먼저 곱해 소수 오차를 막는다)
const discountRate = (item) => Math.floor(((item.regularAmount - item.productAmount) * 100) / item.regularAmount)

// 쿠폰 선택: 쓸 수 있는 쿠폰은 할인 금액과 함께, 쓸 수 없는 쿠폰은 이유와 함께 흐리게(선택 불가)
function CouponSelect({ label, value, options, disabled, onChange }) {
  return (
    <select aria-label={label} value={value || ''} disabled={disabled} onChange={(e) => onChange(e.target.value)}>
      <option value="">사용 안 함</option>
      {options.map((c) => (
        <option key={c.customerCouponId} value={c.customerCouponId} disabled={!c.usable}>
          {c.usable ? `${c.couponName} (−${won(c.discountAmount)})` : `${c.couponName} · ${c.unusableReason}`}
        </option>
      ))}
    </select>
  )
}

// 회원 정보에 받는 분·전화번호·주소가 모두 있어야 기본 배송지로 쓸 수 있다
const hasDefault = (d) => Boolean(d?.receiverName && d?.receiverPhone && d?.deliveryAddress)

const addressFields = [
  { name: 'receiverName', label: '받는 분', required: true, maxLength: 50 },
  phone('receiverPhone', '받는 분 전화번호'),
  { name: 'deliveryAddress', label: '주소', required: true, maxLength: 255 },
]
// 필수가 아닌 항목은 Form 이 라벨 뒤에 (선택)을 붙인다
const requestField = { name: 'deliveryRequest', label: '배송 요청 사항', maxLength: 255 }

export const Amounts = ({ data }) => (
  <dl className="sums">
    <dt>상품 금액</dt><dd>{won(data.totalProductAmount)}</dd>
    <dt>브랜드 쿠폰</dt><dd>−{won(data.totalSellerDiscountAmount)}</dd>
    <dt>플랫폼 쿠폰</dt><dd>−{won(data.totalPlatformDiscountAmount)}</dd>
    <dt>배송비</dt><dd>{won(data.deliveryFee)}</dd>
    <dt className="total">결제 금액</dt><dd className="total">{won(data.paymentAmount)}</dd>
  </dl>
)
