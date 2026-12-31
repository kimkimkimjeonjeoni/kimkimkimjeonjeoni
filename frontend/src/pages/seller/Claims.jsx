import { Fragment, useEffect, useState } from 'react'
import { sellerApi } from '../../api/client'
import { Btn, Form, Loaded, Modal, Pager, Tabs, useAction } from '../../components/ui'
import { CLAIM_REASON, CLAIM_TYPE, ClaimStatus, SELLER_FAULT } from '../../components/Claim'
import { date, dateTime, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { OrderTabs } from './Orders'

// 셀러가 누르는 다음 단계: 요청 → [승인] → 회수 중 → [회수 완료] → 검수 중 → [검수 완료] → 완료
const NEXT = {
  REQUESTED: ['APPROVED', '승인'],
  APPROVED: ['PICKING_UP', '회수 시작'],
  PICKING_UP: ['INSPECTING', '회수 완료'],
}

// 거절은 요청 · 승인 · 검수 단계에서만 (거절 사유 필수)
const REJECTABLE = ['REQUESTED', 'APPROVED', 'INSPECTING']

// 단계마다 셀러에게 보여 줄 안내
const NOTE = {
  REQUESTED: '구매자가 요청했어요. 승인하면 택배 회수를 준비해 주세요.',
  APPROVED: '택배 회수를 접수해 주세요.',
  PICKING_UP: '상품이 돌아오는 중이에요. 받으면 회수 완료를 눌러 주세요.',
  INSPECTING: '받은 상품을 확인해 주세요.',
  COMPLETED: '처리가 끝났어요.',
  REJECTED: '거절했어요. 구매자에게 사유가 안내돼요.',
  WITHDRAWN: '구매자가 요청을 철회했어요.',
}

// 취소는 셀러가 처리하지 않는다. 환불이 끝나야 완료가 되므로 요청 상태면 아직 환불 전이다
const CANCEL_NOTE = {
  REQUESTED: '취소 요청이 접수됐어요. 아직 환불되지 않았어요.',
  COMPLETED: '취소와 환불이 끝났어요.',
  WITHDRAWN: NOTE.WITHDRAWN,
}

// 환불하지 않고 끝난 상태: 환불 금액을 보여 주지 않는다
const NOT_REFUNDED = ['REJECTED', 'WITHDRAWN']

const TYPE_TABS = [['', '전체'], ['RETURN', '반품'], ['EXCHANGE', '교환'], ['CANCEL', '취소']]
const STATUS_OPTIONS = [['', '상태: 전체'], ['REQUESTED', '요청'], ['APPROVED', '승인'], ['PICKING_UP', '회수 중'], ['INSPECTING', '검수 중'], ['COMPLETED', '완료'], ['REJECTED', '거절'], ['WITHDRAWN', '철회']]

// 셀러 반품 내역: 내 브랜드에 들어온 취소 · 반품 · 교환 (한 줄 = 클레임 1건, 번호를 누르면 펼쳐서 처리)
export function SellerClaims() {
  const [query, setQuery] = useState({ page: 0, claimType: '', status: '' })
  const [open, setOpen] = useState(null) // 펼친 클레임 ID
  const claims = useLoad(() => sellerApi.get('/seller/claims', query), [JSON.stringify(query)])

  // 상태를 바꿔 지금 페이지가 비었으면 남아 있는 마지막 페이지로 이동
  useEffect(() => {
    const d = claims.data
    if (d && d.content.length === 0 && d.currentPage > 0) {
      setQuery((q) => ({ ...q, page: Math.max(0, d.totalPages - 1) }))
    }
  }, [claims.data])

  const filter = (change) => {
    setQuery({ ...query, ...change, page: 0 })
    setOpen(null)
  }

  return (
    <div className="stack">
      <div className="row"><h1>주문 내역</h1><OrderTabs /></div>
      <div className="row between">
        <Tabs options={TYPE_TABS} value={query.claimType} onChange={(claimType) => filter({ claimType })} />
        <select className="input" style={{ width: 'auto' }} aria-label="상태" value={query.status} onChange={(e) => filter({ status: e.target.value })}>
          {STATUS_OPTIONS.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </div>
      <Loaded state={claims} empty="들어온 취소 · 반품 · 교환 요청이 없어요.">
        {(d) => {
          // 환불 금액은 서버 응답에 있을 때만 보여 준다
          const showRefund = d.content.some((c) => c.refundAmount !== undefined)
          return (
            <>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>클레임 번호</th><th>유형</th><th>상품</th><th>요청일</th><th>사유</th>
                      {showRefund && <th className="num">환불 예정</th>}
                      <th>상태</th>
                    </tr>
                  </thead>
                  <tbody>
                    {d.content.map((c) => (
                      <Fragment key={c.claimId}>
                        <tr>
                          <td>
                            <button type="button" className="link" aria-expanded={open === c.claimId} onClick={() => setOpen(open === c.claimId ? null : c.claimId)}>
                              {c.claimNumber}
                            </button>
                          </td>
                          <td>{CLAIM_TYPE[c.claimType]}</td>
                          <td>{c.items[0]?.productName}{c.items.length > 1 && <span className="muted"> 외 {c.items.length - 1}건</span>}</td>
                          <td className="date">{date(c.createdAt)}</td>
                          <td>{CLAIM_REASON[c.claimReasonType]}</td>
                          {showRefund && <td className="num">{c.refundAmount == null ? '—' : won(c.refundAmount)}</td>}
                          <td><ClaimStatus value={c.status} /></td>
                        </tr>
                        {open === c.claimId && (
                          <tr>
                            <td colSpan={showRefund ? 7 : 6}><SellerClaimDetail id={c.claimId} onChanged={claims.reload} /></td>
                          </tr>
                        )}
                      </Fragment>
                    ))}
                  </tbody>
                </table>
              </div>
              <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
            </>
          )
        }}
      </Loaded>
    </div>
  )
}

// 펼친 클레임: 상품 · 사유 · 회수지, 처리 버튼
function SellerClaimDetail({ id, onChanged }) {
  const detail = useLoad(() => sellerApi.get(`/seller/claims/${id}`), [id])
  const [run, busy] = useAction()
  const [rejecting, setRejecting] = useState(false)

  const update = async (body, done) => {
    // 동시에 구매자가 철회했으면 서버가 거절하고, 그 이유가 알림으로 뜬다 (실패해도 최신 상태로 다시 불러온다)
    const ok = await run(() => sellerApi.patch(`/seller/claims/${id}/status`, body), done)
    detail.reload()
    onChanged()
    return ok
  }

  return (
    <Loaded state={detail}>
      {(c) => (
        <div className="panel stack">
          <dl className="facts">
            <dt>주문</dt><dd>{c.orderNumber} · 요청 {dateTime(c.createdAt)}</dd>
            <dt>상품</dt>
            <dd>{c.items.map((i) => `${i.productName} ${i.quantity}개`).join(', ')}</dd>
            <dt>사유</dt>
            <dd>
              {CLAIM_REASON[c.claimReasonType]}{c.reason && ` · ${c.reason}`}
              {c.claimType !== 'CANCEL' && (
                <span className="small muted"> (반품 배송비 {SELLER_FAULT.includes(c.claimReasonType) ? '판매자' : '고객'} 부담)</span>
              )}
            </dd>
            {c.pickupAddress && <><dt>회수지</dt><dd>{c.pickupAddress}</dd></>}
            {c.claimType !== 'EXCHANGE' && !NOT_REFUNDED.includes(c.status) && (
              <><dt>{c.status === 'COMPLETED' ? '환불 금액' : '환불 예정'}</dt><dd>{won(c.refundAmount)}{c.shippingFee > 0 && <span className="small muted"> (반품 배송비 {won(c.shippingFee)} 차감)</span>}</dd></>
            )}
            {c.rejectReason && <><dt>거절 사유</dt><dd>{c.rejectReason}</dd></>}
            <dt>처리</dt>
            <dd className="stack" style={{ gap: 'var(--s2)' }}>
              {c.claimType === 'CANCEL' ? (
                <span className="muted">{CANCEL_NOTE[c.status]}</span>
              ) : (
                <>
                  <div className="row">
                    {NEXT[c.status] && (
                      <Btn disabled={busy} onClick={() => update({ status: NEXT[c.status][0] }, '처리 단계를 바꿨어요.')}>{NEXT[c.status][1]}</Btn>
                    )}
                    {c.status === 'INSPECTING' && (
                      // 검수 완료: 반품은 서버가 환불, 재고, 쿠폰 복구까지, 교환은 완료만 처리한다
                      <Btn disabled={busy} onClick={() => update({ status: 'COMPLETED' }, c.claimType === 'EXCHANGE' ? '교환을 완료했어요.' : '환불했어요.')}>
                        {c.claimType === 'EXCHANGE' ? '검수 완료 · 교환 발송' : `검수 완료 · ${won(c.refundAmount)} 환불`}
                      </Btn>
                    )}
                    {REJECTABLE.includes(c.status) && <Btn kind="danger" disabled={busy} onClick={() => setRejecting(true)}>거절</Btn>}
                  </div>
                  <span className="small muted">{NOTE[c.status]}</span>
                </>
              )}
            </dd>
          </dl>
          {rejecting && (
            <Modal title={`${CLAIM_TYPE[c.claimType]} 거절`} onClose={() => setRejecting(false)}>
              <Form
                submit="거절하기"
                fields={[{ name: 'rejectReason', label: '거절 사유', type: 'textarea', required: true, maxLength: 500, hint: '구매자에게 그대로 보여요.' }]}
                onSubmit={async (v) => {
                  if (await update({ status: 'REJECTED', rejectReason: v.rejectReason }, '요청을 거절했어요.')) setRejecting(false)
                }}
              />
            </Modal>
          )}
        </div>
      )}
    </Loaded>
  )
}
