import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Confirm, Empty, Loaded, Pager, Photo, Tabs, useToast } from '../../components/ui'
import { CANCEL_ENABLED, CLAIM_REASON, CLAIM_TYPE, ClaimStatus, ClaimSteps, RefundSums, refundBreakdown, SELLER_FAULT } from '../../components/Claim'
import { date, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

// 반품 · 교환 요청 (주문 상세의 버튼에서 들어온다. ?type=CANCEL 이면 주문 취소)
export function ClaimRequest() {
  const { id } = useParams()
  const [params] = useSearchParams()
  const cancel = params.get('type') === 'CANCEL'
  const order = useLoad(() => customerApi.get(`/customer/orders/${id}`), [id])
  if (cancel && !CANCEL_ENABLED) {
    return (
      <Empty action={<Link className="btn" to={`/my/orders/${id}`}>주문 상세로 가기</Link>}>
        주문 취소는 아직 준비 중이에요.
      </Empty>
    )
  }
  return (
    <Loaded state={order}>
      {(o) => <ClaimForm orderId={Number(id)} order={o} cancel={cancel} firstItemId={Number(params.get('item'))} />}
    </Loaded>
  )
}

function ClaimForm({ orderId, order, cancel, firstItemId }) {
  const navigate = useNavigate()
  const toast = useToast()
  // 취소는 배송 준비 전 상품, 반품 · 교환은 배송 완료 후 7일 이내 상품 (진행 중인 클레임이 있으면 서버가 false로 준다)
  const candidates = order.items.filter((i) => (cancel ? i.cancellable : i.returnable))
  const first = candidates.find((i) => i.orderItemId === firstItemId) || candidates[0]

  const [type, setType] = useState(cancel ? 'CANCEL' : 'RETURN')
  // 주문 상품 ID → 수량 (고르면 남은 수량 전부가 기본값)
  const [picked, setPicked] = useState(() => (first ? { [first.orderItemId]: first.remainingQuantity } : {}))
  const [reasonType, setReasonType] = useState('')
  const [reason, setReason] = useState('')
  const [pickupAddress, setPickupAddress] = useState(order.delivery.deliveryAddress)
  const [editingAddress, setEditingAddress] = useState(false)
  const [estimate, setEstimate] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const attempt = useRef({}) // 같은 내용으로 다시 누르면 같은 키를 써서 중복 취소 · 환불을 막는다

  const items = Object.entries(picked).map(([orderItemId, quantity]) => ({ orderItemId: Number(orderItemId), quantity }))
  // 클레임 하나는 한 브랜드의 상품만 담는다 (브랜드 셀러가 각자 처리)
  const pickedBrandId = candidates.find((i) => picked[i.orderItemId])?.product.brandId
  const reasons = type === 'EXCHANGE' ? SELLER_FAULT : Object.keys(CLAIM_REASON)

  // 예상 환불 금액: 상품 · 수량 · 사유가 바뀔 때마다 서버가 클레임 생성과 같은 방식으로 계산한다 (교환은 환불 없음)
  const estimateKey = items.length > 0 && reasonType && type !== 'EXCHANGE'
    ? JSON.stringify({ orderId, claimType: type, claimReasonType: reasonType, items })
    : null
  useEffect(() => {
    if (!estimateKey) return undefined
    let alive = true
    customerApi.post('/customer/claims/estimate', JSON.parse(estimateKey))
      .then((data) => alive && setEstimate({ key: estimateKey, data }))
      .catch((e) => alive && setEstimate({ key: estimateKey, error: e }))
    return () => {
      alive = false
    }
  }, [estimateKey])
  const shown = estimate?.key === estimateKey ? estimate : null

  const changeType = (next) => {
    setType(next)
    // 교환은 판매자 귀책 사유만 고를 수 있다
    if (next === 'EXCHANGE' && !SELLER_FAULT.includes(reasonType)) setReasonType('')
  }

  const toggle = (item) => {
    setPicked((current) => {
      const next = { ...current }
      if (next[item.orderItemId]) delete next[item.orderItemId]
      else next[item.orderItemId] = item.remainingQuantity
      return next
    })
  }

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const body = {
        orderId,
        claimType: type,
        claimReasonType: reasonType,
        reason: reason.trim() || null,
        pickupAddress: type === 'CANCEL' ? null : pickupAddress.trim(),
        items,
      }
      const content = JSON.stringify(body)
      if (attempt.current.content !== content) attempt.current = { content, id: crypto.randomUUID() }
      const claim = await customerApi.post('/customer/claims', body, { 'Idempotency-Key': attempt.current.id })
      toast(type === 'CANCEL' ? '주문을 취소했어요.' : `${CLAIM_TYPE[type]}을 요청했어요.`)
      navigate(`/my/claims/${claim.claimId}`, { replace: true })
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  const title = cancel ? '주문 취소' : '반품/교환 요청'
  if (candidates.length === 0) {
    return (
      <Empty action={<Link className="btn" to={`/my/orders/${orderId}`}>주문 상세로 가기</Link>}>
        {cancel ? '취소할 수 있는 상품이 없어요.' : '반품 · 교환할 수 있는 상품이 없어요. 배송 완료 후 7일 이내에만 요청할 수 있어요.'}
      </Empty>
    )
  }

  return (
    <form className="stack" onSubmit={submit}>
      <div className="row"><h1>{title}</h1><span className="muted">주문번호 {order.orderNumber}</span></div>
      <div className="two">
        <div className="stack">
          {!cancel && (
            <section className="panel stack">
              <h2>요청 유형</h2>
              <Tabs options={[['RETURN', '반품 (환불)'], ['EXCHANGE', '교환']]} value={type} onChange={changeType} />
              {CANCEL_ENABLED && <p className="small muted">배송 전이면 주문 상세에서 &apos;취소&apos;로 바로 환불받을 수 있어요.</p>}
            </section>
          )}

          <section className="panel stack">
            <h2>{cancel ? '취소할 상품' : `${CLAIM_TYPE[type]}할 상품`}</h2>
            <div>
              {candidates.map((i) => {
                const checked = Boolean(picked[i.orderItemId])
                const otherBrand = !checked && pickedBrandId !== undefined && pickedBrandId !== i.product.brandId
                return (
                  <div key={i.orderItemId} className="line">
                    <input
                      type="checkbox"
                      className="claim-check"
                      checked={checked}
                      disabled={otherBrand}
                      onChange={() => toggle(i)}
                      aria-label={`${i.product.productName} 선택`}
                    />
                    <Photo src={i.product.thumbnailUrl} name={i.product.productName} thumb />
                    <div className="grow">
                      <p className="small muted">{i.product.brandName}</p>
                      <p>{i.product.productName}</p>
                      <p className="small muted">
                        결제 {won(i.paymentAmount)} · {i.quantity}개
                        {i.remainingQuantity < i.quantity && ` (남은 수량 ${i.remainingQuantity}개)`}
                      </p>
                      {otherBrand && <p className="small muted">한 번에 한 브랜드의 상품만 요청할 수 있어요.</p>}
                    </div>
                    {checked && i.remainingQuantity > 1 && (
                      <label className="field">
                        <span>수량</span>
                        <select
                          value={picked[i.orderItemId]}
                          onChange={(e) => setPicked({ ...picked, [i.orderItemId]: Number(e.target.value) })}
                        >
                          {Array.from({ length: i.remainingQuantity }, (_, n) => n + 1).map((n) => <option key={n} value={n}>{n}개</option>)}
                        </select>
                      </label>
                    )}
                  </div>
                )
              })}
            </div>
          </section>

          <section className="panel stack">
            <h2>{cancel ? '취소 사유' : `${CLAIM_TYPE[type]} 사유`}</h2>
            <label className="field">
              <span>사유</span>
              <select value={reasonType} onChange={(e) => setReasonType(e.target.value)} required>
                <option value="">선택해 주세요</option>
                {reasons.map((r) => <option key={r} value={r}>{CLAIM_REASON[r]}</option>)}
              </select>
              {!cancel && (
                <small className="muted">
                  {type === 'EXCHANGE'
                    ? '교환은 상품 불량 · 오배송일 때만 요청할 수 있어요. 단순 변심은 반품 후 다시 주문해 주세요.'
                    : '단순 변심 · 기타 → 반품 배송비 고객 부담, 불량 · 오배송 → 판매자 부담'}
                </small>
              )}
            </label>
            <label className="field">
              <span>자세한 사유{reasonType === 'OTHER' ? '' : ' (선택)'}</span>
              <textarea value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} required={reasonType === 'OTHER'} />
            </label>
          </section>

          {type !== 'CANCEL' && (
            <section className="panel stack">
              <div className="row between">
                <h2>회수지</h2>
                {!editingAddress && <Btn kind="plain mini" onClick={() => setEditingAddress(true)}>변경</Btn>}
              </div>
              {editingAddress ? (
                <label className="field">
                  <span>회수할 주소</span>
                  <input value={pickupAddress} onChange={(e) => setPickupAddress(e.target.value)} maxLength={255} required />
                </label>
              ) : (
                <p>{order.delivery.receiverName} · {pickupAddress}</p>
              )}
            </section>
          )}
        </div>

        <aside className="panel stack">
          <h2>{type === 'EXCHANGE' ? '교환 안내' : '예상 환불 금액'}</h2>
          {type === 'EXCHANGE' ? (
            <p className="small">교환은 환불 없이, 회수한 상품을 확인한 뒤 같은 상품으로 다시 보내 드려요. 반품 배송비는 판매자가 부담해요.</p>
          ) : !estimateKey ? (
            <p className="small muted">상품과 사유를 고르면 환불 금액을 계산해 드려요.</p>
          ) : !shown ? (
            <p className="small muted" role="status">계산 중이에요.</p>
          ) : shown.error ? (
            <p className="error" role="alert">{shown.error.message}</p>
          ) : (
            <>
              <RefundSums type={type} {...shown.data} total="환불 예정" />
              <p className="small muted">{type === 'CANCEL' ? '취소하면 결제 수단으로 바로 환불돼요.' : '브랜드 검수 후 결제 수단으로 환불돼요.'}</p>
            </>
          )}
          {error && <p className="error" role="alert">{Object.values(error.fields || {})[0] || error.message}</p>}
          <button className="btn wide" disabled={busy || items.length === 0}>
            {busy ? '처리 중이에요' : cancel ? '주문 취소하기' : `${CLAIM_TYPE[type]} 요청하기`}
          </button>
        </aside>
      </div>
    </form>
  )
}

// 취소/반품 내역 (한 줄 = 클레임 1건)
export function Claims() {
  const [page, setPage] = useState(0)
  const claims = useLoad(() => customerApi.get('/customer/claims', { page }), [page])
  return (
    <div className="stack">
      <h1>취소/반품 내역</h1>
      <Loaded state={claims} empty="취소 · 반품 · 교환 요청 내역이 없어요.">
        {(d) => (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>클레임 번호</th><th>유형</th><th>상품</th><th>요청일</th><th>상태</th><th className="num">환불 금액</th></tr>
                </thead>
                <tbody>
                  {d.content.map((c) => (
                    <tr key={c.claimId}>
                      <td><Link to={`/my/claims/${c.claimId}`}>{c.claimNumber}</Link></td>
                      <td>{CLAIM_TYPE[c.claimType]}</td>
                      <td>{c.productName}{c.itemCount > 1 && <span className="muted"> 외 {c.itemCount - 1}건</span>}</td>
                      <td className="date">{date(c.requestedAt)}</td>
                      <td><ClaimStatus value={c.status} /></td>
                      <td className="num">
                        {c.refundAmount == null || c.claimType === 'EXCHANGE' ? (
                          <span className="muted">—</span>
                        ) : (
                          <>{won(c.refundAmount)}{c.status !== 'COMPLETED' && <span className="small muted"> 예정</span>}</>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
    </div>
  )
}

// 취소/반품 상세: 진행 단계, 상품 · 사유 · 회수지, 환불 금액 내역, 철회
export function ClaimDetail() {
  const { id } = useParams()
  const claim = useLoad(() => customerApi.get(`/customer/claims/${id}`), [id])
  const [withdrawing, setWithdrawing] = useState(false)
  const toast = useToast()
  return (
    <Loaded state={claim}>
      {(c) => (
        <div className="stack-l">
          <div className="stack">
            <Link to="/my/claims" className="small">‹ 목록</Link>
            <div className="row">
              <h1>취소/반품 상세</h1>
              <span className="status claim-type">{CLAIM_TYPE[c.claimType]}</span>
              <ClaimStatus value={c.status} />
            </div>
            <p className="muted">{c.claimNumber} · 요청일 {date(c.requestedAt)}</p>
            <ClaimSteps type={c.claimType} status={c.status} />
            {c.status === 'REJECTED' && <p className="note">판매자가 요청을 거절했어요. 사유: {c.rejectReason}</p>}
            {c.status === 'WITHDRAWN' && <p className="note">철회한 요청이에요.</p>}
          </div>
          <div className="two">
            <section className="panel stack">
              <h2>요청 내용</h2>
              <div>
                {c.items.map((i) => (
                  <div key={i.orderItemId} className="line">
                    <Photo src={i.thumbnailUrl} name={i.productName} thumb />
                    <div className="grow">
                      <Link to={`/products/${i.productId}`}>{i.productName}</Link>
                      <p className="small muted">{i.quantity}개 · 상품 금액 {won(i.productAmount)}</p>
                    </div>
                  </div>
                ))}
              </div>
              <dl className="facts">
                <dt>주문번호</dt><dd>{c.orderNumber}</dd>
                <dt>사유</dt><dd>{CLAIM_REASON[c.claimReasonType]}{c.reason && ` · ${c.reason}`}</dd>
                {c.pickupAddress && <><dt>회수지</dt><dd>{c.pickupAddress}</dd></>}
              </dl>
              {c.status === 'REQUESTED' && (
                <div className="row">
                  <Btn kind="plain" onClick={() => setWithdrawing(true)}>{CLAIM_TYPE[c.claimType]} 철회</Btn>
                  <span className="small muted">철회는 판매자가 처리하기 전(요청 단계)까지만 가능해요.</span>
                </div>
              )}
            </section>
            <aside className="panel stack">
              {c.claimType === 'EXCHANGE' ? (
                <>
                  <h2>교환 안내</h2>
                  <p className="small">회수한 상품을 확인한 뒤 같은 상품으로 다시 보내 드려요. 환불 금액은 없어요.</p>
                </>
              ) : c.refundAmount == null ? (
                <>
                  <h2>환불 금액</h2>
                  <p className="small muted">{c.status === 'REJECTED' ? '거절된 요청이라 환불되지 않아요.' : '철회한 요청이라 환불되지 않아요.'}</p>
                </>
              ) : (
                <>
                  <h2>{c.status === 'COMPLETED' ? '환불 금액' : '환불 예정 금액'}</h2>
                  <RefundSums {...refundBreakdown(c)} total={c.status === 'COMPLETED' ? '환불 완료' : '환불 예정'} />
                  {c.status !== 'COMPLETED' && (
                    <p className="small muted">{c.claimType === 'CANCEL' ? '결제 수단으로 환불돼요.' : '브랜드 검수가 끝나면 결제 수단으로 환불돼요.'}</p>
                  )}
                </>
              )}
            </aside>
          </div>
          {withdrawing && (
            <Confirm
              title={`${CLAIM_TYPE[c.claimType]} 철회`}
              action="철회하기"
              danger
              onClose={() => setWithdrawing(false)}
              onConfirm={async () => {
                await customerApi.patch(`/customer/claims/${id}/withdraw`)
                toast('요청을 철회했어요.')
                claim.reload()
              }}
            >
              이 {CLAIM_TYPE[c.claimType]} 요청을 철회할까요? 철회한 요청은 되돌릴 수 없어요.
              {c.claimType === 'CANCEL'
                ? ' 배송 준비가 시작되면 다시 취소할 수 없어요.'
                : ' 다시 요청하려면 반품 기간(배송 완료 후 7일) 안이어야 해서, 기간이 지났으면 다시 요청할 수 없어요.'}
            </Confirm>
          )}
        </div>
      )}
    </Loaded>
  )
}
