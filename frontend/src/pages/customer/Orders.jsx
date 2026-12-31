import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { CANCEL_ENABLED } from '../../components/Claim'
import { Btn, Confirm, Form, Loaded, Modal, Pager, Photo, Status, Tabs, useToast } from '../../components/ui'
import { dateTime, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { Amounts } from './Checkout'

const FILTER = [['', '전체'], ['PENDING_PAYMENT', '결제 대기'], ['PAID', '결제 완료'], ['COMPLETED', '주문 완료'], ['CANCELLED', '취소']]

export const ratingField = { name: 'rating', label: '별점', type: 'select', asNumber: true, required: true, options: [5, 4, 3, 2, 1].map((n) => [n, `${'★'.repeat(n)} ${n}점`]) }
export const reviewField = { name: 'content', label: '내용', type: 'textarea', required: true, maxLength: 1000 }

export function Orders() {
  const [query, setQuery] = useState({ page: 0, status: '', keyword: '' })
  const orders = useLoad(() => customerApi.get('/customer/orders', query), [JSON.stringify(query)])
  return (
    <div className="stack">
      <h1>주문 내역</h1>
      <p className="muted">최근 6개월 주문을 보여드려요.</p>
      <div className="row between">
        <Tabs options={FILTER} value={query.status} onChange={(status) => setQuery({ ...query, status, page: 0 })} />
        <form className="search" onSubmit={(e) => { e.preventDefault(); setQuery({ ...query, page: 0, keyword: new FormData(e.target).get('keyword') }) }}>
          <input className="input" name="keyword" type="search" aria-label="주문 검색" placeholder="상품 이름" maxLength={100} />
          <button className="btn">검색</button>
        </form>
      </div>
      <Loaded state={orders} empty="해당하는 주문이 없어요.">
        {(d) => (
          <>
            <div>
              {d.content.map((o) => (
                <div key={o.orderId} className="line">
                  <Photo src={o.thumbnailUrl} name={o.orderName} thumb />
                  <div className="grow">
                    <p className="small muted">{dateTime(o.orderedAt)}</p>
                    <Link to={`/my/orders/${o.orderId}`}>{o.orderName}</Link>
                    <p>{won(o.paymentAmount)}</p>
                  </div>
                  <Status value={o.status} />
                </div>
              ))}
            </div>
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
    </div>
  )
}

// 주문 상품 배송 단계 (취소·반품은 단계 대신 상태 표시만)
const STEPS = [['ORDERED', '주문 접수'], ['PREPARING', '배송 준비'], ['DELIVERING', '배송 중'], ['DELIVERED', '배송 완료'], ['CONFIRMED', '구매 확정']]

function ItemSteps({ status }) {
  const found = STEPS.findIndex(([value]) => value === status)
  if (found < 0) return null
  // 구매 확정은 마지막 단계까지 끝난 상태라 모두 완료로 보여 준다
  const current = status === 'CONFIRMED' ? STEPS.length : found
  return (
    <ol className="steps" aria-label={`배송 단계: ${STEPS[Math.min(found, STEPS.length - 1)][1]}`}>
      {STEPS.map(([value, label], index) => (
        <li key={value} className={index < current ? 'done' : index === current ? 'current' : ''} aria-current={index === current ? 'step' : undefined}>
          <span className="seg" aria-hidden="true" />
          <span>{label}</span>
        </li>
      ))}
    </ol>
  )
}

// 결제 대기 주문이 자동으로 취소되는 시각 (주문 후 30분, 서버의 만료 시간과 같음)
const PAYMENT_DEADLINE_MINUTES = 30
const paymentDeadline = (orderedAt) => {
  const deadline = new Date(orderedAt)
  deadline.setMinutes(deadline.getMinutes() + PAYMENT_DEADLINE_MINUTES)
  return deadline.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit', hour12: false })
}

export function OrderDetail() {
  const { id } = useParams()
  const order = useLoad(() => customerApi.get(`/customer/orders/${id}`), [id])
  const [reviewing, setReviewing] = useState(null)
  const [confirming, setConfirming] = useState(null)
  const toast = useToast()
  return (
    <Loaded state={order}>
      {(o) => (
        <div className="stack-l">
          <div className="stack">
            <div className="row"><h1>주문 상세</h1><Status value={o.status} /></div>
            <p className="muted">{o.orderNumber}, {dateTime(o.orderedAt)}</p>
            {o.status === 'PENDING_PAYMENT' && <p className="note">결제가 완료되지 않은 주문이에요. {paymentDeadline(o.orderedAt)}까지 결제하지 않으면 자동으로 취소돼요.</p>}
            {o.status === 'CANCELLED' && <p className="note">{o.paidAt ? '모든 상품이 취소되거나 반품된 주문이에요.' : '결제 시간이 지나 자동으로 취소된 주문이에요.'}</p>}
          </div>
          <section>
            <h2>주문 상품</h2>
            {o.items.map((i) => (
              <div key={i.orderItemId} className="line">
                <Photo src={i.product.thumbnailUrl} name={i.product.productName} thumb />
                <div className="grow">
                  <p className="small muted">{i.product.brandName}</p>
                  <Link to={`/products/${i.product.productId}`}>{i.product.productName}</Link>
                  <p>
                    {won(i.paymentAmount)} <span className="muted">({i.quantity}개{i.remainingQuantity < i.quantity && `, 환불 후 남은 수량 ${i.remainingQuantity}개`})</span>
                  </p>
                  {/* 결제 전 주문은 아직 배송 단계가 없다 */}
                  {o.paidAt && <ItemSteps status={i.status} />}
                </div>
                <Status value={i.status} />
                {CANCEL_ENABLED && i.cancellable && <Link className="btn plain mini" to={`/my/orders/${id}/claim?type=CANCEL&item=${i.orderItemId}`}>취소</Link>}
                {i.confirmable && <Btn kind="mini" onClick={() => setConfirming(i)}>구매 확정</Btn>}
                {i.returnable && <Link className="btn plain mini" to={`/my/orders/${id}/claim?item=${i.orderItemId}`}>반품 · 교환</Link>}
                {i.status === 'CONFIRMED' && <Btn kind="plain mini" onClick={() => setReviewing(i)}>리뷰 쓰기</Btn>}
              </div>
            ))}
          </section>
          <section className="form-grid">
            <div className="panel stack">
              <h2>배송지</h2>
              <dl className="facts">
                <dt>받는 분</dt><dd>{o.delivery.receiverName}</dd>
                <dt>전화번호</dt><dd>{o.delivery.receiverPhone}</dd>
                <dt>주소</dt><dd>{o.delivery.deliveryAddress}</dd>
                <dt>요청 사항</dt><dd>{o.delivery.deliveryRequest || '없음'}</dd>
              </dl>
            </div>
            <div className="panel stack">
              <h2>결제</h2>
              <Amounts data={o} />
              <p className="small">
                <Status value={o.paymentStatus} /> {o.paidAt && dateTime(o.paidAt)}
                {o.refundedAmount > 0 && ` 환불 ${won(o.refundedAmount)}`}
              </p>
            </div>
          </section>
          <div className="row">
            <Link to={`?inquiry=new&orderId=${id}`}>이 주문 문의하기</Link>
            <Link to="/my/claims">취소/반품 내역 보기</Link>
          </div>
          {confirming && (
            <Confirm
              title="구매 확정"
              action="구매 확정"
              // 요청 중에 닫고 다른 상품을 열었으면, 먼저 보낸 요청이 끝나도 새로 연 창은 닫지 않는다
              onClose={() => setConfirming((current) => (current === confirming ? null : current))}
              onConfirm={async () => {
                await customerApi.patch(`/customer/orders/${id}/items/${confirming.orderItemId}/confirm`)
                toast('구매를 확정했어요.')
                order.reload()
              }}
            >
              {confirming.product.productName} 구매를 확정할까요? 확정한 뒤에는 반품할 수 없어요.
            </Confirm>
          )}
          {reviewing && (
            <Modal title={`${reviewing.product.productName} 리뷰`} onClose={() => setReviewing(null)}>
              <Form
                submit="리뷰 올리기"
                onClose={() => setReviewing(null)}
                fields={[ratingField, reviewField]}
                onSubmit={async (v) => {
                  await customerApi.post('/customer/reviews', { orderItemId: reviewing.orderItemId, ...v })
                  toast('리뷰를 올렸어요.')
                }}
              />
            </Modal>
          )}
        </div>
      )}
    </Loaded>
  )
}
