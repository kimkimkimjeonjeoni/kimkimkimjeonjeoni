import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { ProductGrid } from '../../components/ProductCard'
import { Loaded, Pager } from '../../components/ui'
import { date } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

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
          <Loaded state={products} empty="아직 판매 중인 상품이 없어요.">{(list) => <ProductGrid products={list} />}</Loaded>
        </div>
      )}
    </Loaded>
  )
}
