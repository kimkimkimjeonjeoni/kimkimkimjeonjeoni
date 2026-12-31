import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { ProductGrid } from '../../components/ProductCard'
import { Btn, Loaded, Pager, useAction } from '../../components/ui'
import { couponRule, date, dateTime, num } from '../../lib/format'
import { useLoad, useSession } from '../../lib/hooks'
import { Coupon } from './Coupons'

export function Brands() {
  const [page, setPage] = useState(0)
  const brands = useLoad(() => customerApi.get('/customer/brands', { page }), [page])
  return (
    <div className="stack">
      <h1>브랜드</h1>
      <Loaded state={brands} empty="아직 입점한 브랜드가 없어요.">
        {(d) => (
          <>
            <ul className="coupons">
              {d.content.map((b) => <li key={b.brandId} className="panel"><Link to={`/brands/${b.brandId}`}>{b.name}</Link></li>)}
            </ul>
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
    </div>
  )
}

function BrandCoupons({ brandId }) {
  const session = useSession('customer')
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [run, busy] = useAction()
  const coupons = useLoad(() => customerApi.get(`/brands/${brandId}/coupons`), [brandId])
  // shortcut: 새로고침하면 사라진다. 쿠폰 목록 API가 발급 여부를 주면 그 값을 쓴다
  const [issued, setIssued] = useState([])

  const issue = async (couponId) => {
    if (!session) return navigate('/login', { state: { from: pathname } })
    const ok = await run(() => customerApi.post('/customer/user-coupons', { couponId }), '쿠폰을 받았어요. 주문서에서 쓸 수 있어요.')
    if (ok) setIssued((ids) => [...ids, couponId])
    coupons.reload()
  }

  return (
    <section className="stack">
      <h2>브랜드 쿠폰</h2>
      <Loaded state={coupons} empty="지금 받을 수 있는 쿠폰이 없어요.">
        {(list) => (
          <ul className="coupons">
            {list.map((c) => (
              <Coupon key={c.couponId} coupon={c}>
                <p className="small muted">{dateTime(c.validEndAt)}까지 사용, {num(c.remainingQuantity)}장 남음</p>
                <Btn disabled={busy || (session && issued.includes(c.couponId))} onClick={() => issue(c.couponId)}>{session && issued.includes(c.couponId) ? '발급 완료' : '쿠폰 받기'}</Btn>
              </Coupon>
            ))}
          </ul>
        )}
      </Loaded>
    </section>
  )
}

export function BrandDetail() {
  const { id } = useParams()
  const brand = useLoad(() => customerApi.get(`/customer/brands/${id}`), [id])
  // 브랜드별 상품 API가 없어서 최신 상품 200개 안에서 골라 보여준다
  const products = useLoad(async () => {
    const d = await customerApi.get('/customer/products', { size: 200 })
    return d.content.filter((p) => String(p.brandId) === id)
  }, [id])
  return (
    <Loaded state={brand}>
      {(b) => (
        <div className="stack">
          <h1>{b.name}</h1>
          <p className="muted">{date(b.createdAt)}에 입점했어요.</p>
          <BrandCoupons key={id} brandId={id} />
          <h2>상품</h2>
          <Loaded state={products} empty="아직 판매 중인 상품이 없어요.">{(list) => <ProductGrid products={list} />}</Loaded>
        </div>
      )}
    </Loaded>
  )
}
