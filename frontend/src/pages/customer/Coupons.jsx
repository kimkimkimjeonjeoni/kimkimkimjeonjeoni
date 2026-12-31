import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Btn, Loaded, Pager, Status, Tabs, useAction } from '../../components/ui'
import { couponRule, dateTime, discount, GRADE, num, won } from '../../lib/format'
import { useLoad, useSession } from '../../lib/hooks'

export const Coupon = ({ coupon, children }) => (
  <li className="coupon">
    <strong>{discount(coupon)}</strong>
    <h3>{coupon.name || coupon.couponName}</h3>
    <p className="small">{couponRule(coupon)}</p>
    {children}
  </li>
)

export function CouponEvents() {
  const session = useSession('customer')
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [page, setPage] = useState(0)
  const [run, busy] = useAction()
  const events = useLoad(() => customerApi.get('/coupon-events', { page }), [page])

  const issue = async (couponId) => {
    if (!session) return navigate('/login', { state: { from: pathname } })
    await run(() => customerApi.post('/customer/user-coupons', { couponId }), '쿠폰을 받았어요. 주문서에서 쓸 수 있어요.')
    events.reload()
  }

  return (
    <div className="stack">
      <h1>선착순 쿠폰</h1>
      <Loaded state={events} empty="지금 받을 수 있는 쿠폰이 없어요.">
        {(d) => (
          <>
            <ul className="coupons">
              {d.content.map((e) => {
                const opened = new Date(e.openAt) <= new Date()
                const soldOut = e.remainingQuantity <= 0
                return (
                  <Coupon key={e.couponEventId} coupon={e}>
                    <p className="small muted">{opened ? `${dateTime(e.issueEndAt)}까지, ${num(e.remainingQuantity)}장 남음` : `${dateTime(e.openAt)}에 열려요`}</p>
                    <Btn disabled={busy || !opened || soldOut} onClick={() => issue(e.couponId)}>{!opened ? '오픈 전' : soldOut ? '모두 나갔어요' : '쿠폰 받기'}</Btn>
                  </Coupon>
                )
              })}
            </ul>
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      <GradeBenefits />
    </div>
  )
}

function GradeBenefits() {
  const grades = useLoad(() => customerApi.get('/customer/grades'), [])
  if (!grades.data?.length) return null
  return (
    <section className="panel stack">
      <h2>등급 혜택</h2>
      <p className="small muted">매월 1일에 등급별 쿠폰을 드려요.</p>
      <dl className="facts">
        {grades.data.map((g) => (
          <div key={g.gradeId} style={{ display: 'contents' }}><dt>{GRADE[g.name]}</dt><dd>누적 {won(g.minAmount)}부터, {g.couponName}</dd></div>
        ))}
      </dl>
    </section>
  )
}

export function MyCoupons() {
  const [query, setQuery] = useState({ status: 'UNUSED', page: 0 })
  const coupons = useLoad(() => customerApi.get('/customer/user-coupons', query), [JSON.stringify(query)])
  return (
    <div className="stack">
      <h1>내 쿠폰</h1>
      <Tabs options={[['UNUSED', '사용 가능'], ['USED', '사용 완료'], ['EXPIRED', '기간 만료']]} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={coupons} empty="해당하는 쿠폰이 없어요.">
        {(d) => (
          <>
            <ul className="coupons">
              {d.content.map((c) => (
                <Coupon key={c.customerCouponId} coupon={c}>
                  <p className="small muted">{c.usedAt ? `${dateTime(c.usedAt)}에 사용` : `${dateTime(c.expiresAt)}까지`}</p>
                  <Status value={c.status} />
                </Coupon>
              ))}
            </ul>
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
    </div>
  )
}
