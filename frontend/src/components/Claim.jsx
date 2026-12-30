import { won } from '../lib/format'

// 클레임 화면 공통: 유형 · 상태 · 사유 이름, 진행 단계, 환불 금액 내역

// 취소는 요청 즉시 환불까지 처리된다 (false로 바꾸면 취소 버튼과 화면을 숨긴다)
export const CANCEL_ENABLED = true

export const CLAIM_TYPE = { CANCEL: '취소', RETURN: '반품', EXCHANGE: '교환' }

// [화면에 보일 이름, 색] (주문 상태의 COMPLETED '주문 완료'와 겹치지 않게 따로 둔다)
const CLAIM_STATUS = {
  REQUESTED: ['요청', 'wait'],
  APPROVED: ['승인'],
  PICKING_UP: ['회수 중'],
  INSPECTING: ['검수 중'],
  COMPLETED: ['완료', 'good'],
  REJECTED: ['거절', 'bad'],
  WITHDRAWN: ['철회'],
}

export const CLAIM_REASON = { CHANGE_OF_MIND: '단순 변심', DEFECT: '상품 불량', WRONG_ITEM: '오배송 · 상품 상이', OTHER: '기타' }

// 판매자 귀책 사유: 반품 배송비를 판매자가 내고, 교환은 이 사유로만 요청할 수 있다
export const SELLER_FAULT = ['DEFECT', 'WRONG_ITEM']

export function ClaimStatus({ value }) {
  const [name, tone = ''] = CLAIM_STATUS[value] || [value]
  return <span className={`status ${tone}`}>{name}</span>
}

// 진행 단계 (취소는 요청 즉시 완료라 두 단계, 거절 · 철회는 단계 대신 안내를 보여 준다)
const STEPS = [['REQUESTED', '요청'], ['APPROVED', '승인'], ['PICKING_UP', '회수 중'], ['INSPECTING', '검수 중'], ['COMPLETED', '완료']]
const CANCEL_STEPS = [['REQUESTED', '요청'], ['COMPLETED', '완료']]

export function ClaimSteps({ type, status }) {
  const steps = type === 'CANCEL' ? CANCEL_STEPS : STEPS
  const found = steps.findIndex(([value]) => value === status)
  if (found < 0) return null
  // 완료는 마지막 단계까지 끝난 상태라 모두 채운다
  const current = status === 'COMPLETED' ? steps.length : found
  return (
    <ol className="steps" style={{ gridTemplateColumns: `repeat(${steps.length}, minmax(0, 1fr))` }} aria-label={`진행 단계: ${steps[found][1]}`}>
      {steps.map(([value, label], index) => (
        <li key={value} className={index < current ? 'done' : index === current ? 'current' : ''} aria-current={index === current ? 'step' : undefined}>
          <span className="seg" aria-hidden="true" />
          <span>{label}</span>
        </li>
      ))}
    </ol>
  )
}

// 환불 금액 내역: 상품 금액 - 할인(이 상품 분) - 반품 배송비 + 배송비 환불(전체 취소일 때) = 환불 금액
export function RefundSums({ type, productAmount, discountAmount, shippingFee, deliveryFeeRefund, refundAmount, total }) {
  return (
    <dl className="sums">
      <dt>상품 금액</dt><dd>{won(productAmount)}</dd>
      <dt>쿠폰 할인 <span className="small muted">(이 상품 분)</span></dt><dd>−{won(discountAmount)}</dd>
      {type !== 'CANCEL' && (
        <>
          <dt>반품 배송비</dt>
          <dd>{shippingFee > 0 ? `−${won(shippingFee)}` : <>{won(0)} <span className="small muted">(판매자 부담)</span></>}</dd>
        </>
      )}
      {deliveryFeeRefund > 0 && <><dt>배송비 환불</dt><dd>+{won(deliveryFeeRefund)}</dd></>}
      <dt className="total">{total}</dt><dd className="total">{won(refundAmount)}</dd>
    </dl>
  )
}

// 클레임 상세의 상품별 금액으로 환불 내역을 만든다 (배송비 환불은 취소에만 있다 = 환불 금액 - 상품 환불액)
export function refundBreakdown(claim) {
  const productAmount = claim.items.reduce((sum, i) => sum + i.productAmount, 0)
  const itemRefundAmount = claim.items.reduce((sum, i) => sum + i.refundAmount, 0)
  return {
    type: claim.claimType,
    productAmount,
    discountAmount: productAmount - itemRefundAmount,
    shippingFee: claim.shippingFee,
    deliveryFeeRefund: claim.claimType === 'CANCEL' ? claim.refundAmount - itemRefundAmount : 0,
    refundAmount: claim.refundAmount,
  }
}
