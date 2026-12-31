import { Fragment, useEffect, useState } from 'react'
import { NavLink } from 'react-router-dom'
import { sellerApi } from '../../api/client'
import { Btn, Loaded, Pager, Status, Tabs, useAction } from '../../components/ui'
import { date, dateTime, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

// 셀러가 바꿀 수 있는 다음 단계 (다음 단계로만 변경 가능)
const NEXT = {
  ORDERED: ['PREPARING', '배송 준비로 변경'],
  PREPARING: ['DELIVERING', '배송 중으로 변경'],
  DELIVERING: ['DELIVERED', '배송 완료로 변경'],
}

// 다음 단계가 없는 상태에서 보여 줄 안내
const NO_ACTION = {
  DELIVERED: '구매 확정 대기 (배송 완료 7일 후 자동 확정)',
}

// [상태, 이름, 통계 응답의 필드]
const STATUSES = [
  ['ORDERED', '주문 접수', 'orderedCount'],
  ['PREPARING', '배송 준비', 'preparingCount'],
  ['DELIVERING', '배송 중', 'deliveringCount'],
  ['DELIVERED', '배송 완료', 'deliveredCount'],
  ['CONFIRMED', '구매 확정', 'confirmedCount'],
  ['CANCELLED', '취소', 'cancelledCount'],
  ['RETURNED', '반품', 'returnedCount'],
]

// 기본 기간: 최근 3개월 (서버 기본값과 같음)
const isoDate = (d) => d.toLocaleDateString('sv-SE')
const monthsAgo = (months) => {
  const d = new Date()
  const day = d.getDate()
  d.setDate(1)
  d.setMonth(d.getMonth() - months)
  // 그 달에 없는 날짜면 말일로 맞춘다 (예: 5월 31일의 3개월 전 = 2월 28일)
  const lastDay = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  d.setDate(Math.min(day, lastDay))
  return isoDate(d)
}

// 주문 내역 안의 하위 탭: 주문 / 반품 내역 (취소 · 반품 · 교환)
export const OrderTabs = () => (
  <nav className="tabs" aria-label="주문 내역 메뉴">
    <NavLink to="/seller/orders" end>주문</NavLink>
    <NavLink to="/seller/orders/returns">반품 내역</NavLink>
  </nav>
)

// 셀러 주문 내역: 주문 상품 단위 (한 주문에 내 상품이 여러 개면 줄이 나뉨), 결제된 주문만
export function SellerOrders() {
  const [query, setQuery] = useState({ page: 0, status: '', keyword: '', sortOrder: 'DESC', startDate: monthsAgo(3), endDate: isoDate(new Date()) })
  const [open, setOpen] = useState(null) // 펼친 주문 상품 ID

  const items = useLoad(() => sellerApi.get('/seller/order-items', query), [JSON.stringify(query)])
  const summary = useLoad(
    () => sellerApi.get('/seller/order-items/summary', { startDate: query.startDate, endDate: query.endDate }),
    [query.startDate, query.endDate],
  )
  const reload = () => {
    items.reload()
    summary.reload()
  }

  // 상태를 바꿔 지금 페이지가 비었으면 남아 있는 마지막 페이지로 이동
  useEffect(() => {
    const d = items.data
    if (d && d.content.length === 0 && d.currentPage > 0) {
      setQuery((q) => ({ ...q, page: Math.max(0, d.totalPages - 1) }))
    }
  }, [items.data])

  // 상태 탭 + 개수 (기간은 목록과 같음)
  const counts = summary.data || {}
  const total = STATUSES.reduce((sum, [, , field]) => sum + (counts[field] || 0), 0)
  const tabs = [['', `전체 ${num(total)}`], ...STATUSES.map(([value, label, field]) => [value, `${label} ${num(counts[field] || 0)}`])]

  const search = (e) => {
    e.preventDefault()
    setQuery({ ...query, ...Object.fromEntries(new FormData(e.target)), page: 0 })
    setOpen(null)
  }

  return (
    <div className="stack">
      <div className="row"><h1>주문 내역</h1><OrderTabs /></div>
      <Tabs options={tabs} value={query.status} onChange={(status) => { setQuery({ ...query, status, page: 0 }); setOpen(null) }} />
      <form className="row" onSubmit={search}>
        <label className="field"><span>기간</span><input name="startDate" type="date" defaultValue={query.startDate} required aria-label="시작일" /></label>
        <span style={{ alignSelf: 'end', paddingBottom: 10 }}>~</span>
        <label className="field"><span>&nbsp;</span><input name="endDate" type="date" defaultValue={query.endDate} required aria-label="종료일" /></label>
        <label className="field" style={{ flex: 1, minWidth: 200 }}><span>검색</span><input name="keyword" type="search" maxLength={100} placeholder="주문번호 · 상품명" defaultValue={query.keyword} /></label>
        <label className="field"><span>정렬</span>
          <select name="sortOrder" defaultValue={query.sortOrder}><option value="DESC">최신순</option><option value="ASC">오래된 순</option></select>
        </label>
        <button className="btn" style={{ alignSelf: 'end' }}>확인</button>
      </form>
      <Loaded state={items} empty="해당하는 주문이 없어요.">
        {(d) => (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>주문번호</th><th>주문일</th><th>상품</th><th className="num">수량</th><th className="num">결제 금액</th><th>수령인</th><th>상태</th></tr>
                </thead>
                <tbody>
                  {d.content.map((i) => (
                    <Fragment key={i.orderItemId}>
                      <tr>
                        <td>
                          <button type="button" className="link" aria-expanded={open === i.orderItemId} onClick={() => setOpen(open === i.orderItemId ? null : i.orderItemId)}>
                            {i.orderNumber}
                          </button>
                        </td>
                        <td className="date">{date(i.orderedAt)}</td>
                        <td>{i.product.productName}</td>
                        <td className="num">{i.quantity}{i.remainingQuantity < i.quantity && <span className="small muted"> (남은 수량 {i.remainingQuantity})</span>}</td>
                        <td className="num">{won(i.paymentAmount)}</td>
                        <td>{i.receiverName}</td>
                        <td><Status value={i.status} /></td>
                      </tr>
                      {open === i.orderItemId && (
                        <tr>
                          <td colSpan={7}><OrderItemDetail id={i.orderItemId} onChanged={reload} /></td>
                        </tr>
                      )}
                    </Fragment>
                  ))}
                </tbody>
              </table>
            </div>
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
    </div>
  )
}

// 펼친 주문 상품: 금액(이 상품 기준), 배송 정보, 상태 변경
function OrderItemDetail({ id, onChanged }) {
  const detail = useLoad(() => sellerApi.get(`/seller/order-items/${id}`), [id])
  const [run, busy] = useAction()

  const advance = async (next) => {
    // 진행 중인 클레임이 있으면 서버가 거절하고, 그 이유가 알림으로 뜬다
    const done = await run(() => sellerApi.patch(`/seller/order-items/${id}/status`, { status: next }), '주문 상태를 바꿨어요.')
    if (done) {
      detail.reload()
      onChanged()
    }
  }

  return (
    <Loaded state={detail}>
      {(o) => (
        <div className="panel stack">
          <dl className="facts">
            <dt>금액 <span className="small muted">(이 상품 기준)</span></dt>
            <dd>
              상품 금액 {won(o.productAmount)} · 셀러 쿠폰 −{won(o.sellerDiscountAmount)} <span className="small muted">(셀러 부담)</span> · 플랫폼 쿠폰 −{won(o.platformDiscountAmount)} <span className="small muted">(플랫폼 부담)</span> · <strong>결제 {won(o.paymentAmount)}</strong>
            </dd>
            <dt>배송 정보</dt>
            <dd>{o.delivery.receiverName} · {o.delivery.receiverPhone} · {o.delivery.deliveryAddress} · 요청: {o.delivery.deliveryRequest || '-'}</dd>
            {o.deliveredAt && <><dt>배송 완료</dt><dd>{dateTime(o.deliveredAt)}</dd></>}
            {o.confirmedAt && <><dt>구매 확정</dt><dd>{dateTime(o.confirmedAt)}</dd></>}
            <dt>상태 변경</dt>
            <dd>
              {NEXT[o.status] ? (
                <Btn disabled={busy} onClick={() => advance(NEXT[o.status][0])}>{NEXT[o.status][1]}</Btn>
              ) : (
                <span className="muted">{NO_ACTION[o.status] || '처리할 작업 없음'}</span>
              )}
            </dd>
          </dl>
        </div>
      )}
    </Loaded>
  )
}
