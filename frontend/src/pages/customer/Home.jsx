import { Link } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { ProductCard, ProductGrid } from '../../components/ProductCard'
import { Loaded, Photo, Price } from '../../components/ui'
import { dateTime, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export default function Home() {
  const latest = useLoad(() => customerApi.get('/customer/products', { size: 12 }), [])
  const popular = useLoad(() => customerApi.get('/customer/products', { size: 3, sort: 'likeCount,desc' }), [])
  const keywords = useLoad(() => customerApi.get('/customer/search/popular-keywords'), [])
  const categories = useLoad(() => customerApi.get('/customer/categories/popular'), [])

  return (
    <>
      <section className="stall">
        <div className="wrap stall-in">
          <div className="stack">
            <h1>여러 브랜드를 한 장바구니에 담으세요</h1>
            <p>브랜드가 달라도 한 번에 주문하고, 브랜드 쿠폰과 플랫폼 쿠폰을 함께 써요.</p>
            <div className="row">
              <Link className="btn" to="/products">상품 둘러보기</Link>
              <Link className="btn plain" to="/coupons">쿠폰 받기</Link>
            </div>
          </div>
          <div className="stall-goods">
            {(popular.data?.content || []).map((p) => <ProductCard key={p.id} product={p} />)}
          </div>
        </div>
      </section>

      <div className="wrap main stack-l">
        {(keywords.data?.length > 0 || categories.data?.length > 0) && (
          <section className="stack">
            {keywords.data?.length > 0 && (
              <div className="stack">
                <h2>많이 찾는 검색어</h2>
                <div className="ranks">
                  {keywords.data.map((k) => (
                    <Link key={k.rank} to={`/products?keyword=${encodeURIComponent(k.keyword)}`}><b>{k.rank}</b>{k.keyword}</Link>
                  ))}
                </div>
              </div>
            )}
            {categories.data?.length > 0 && (
              <div className="stack">
                <h2>많이 보는 카테고리</h2>
                <div className="ranks">
                  {categories.data.map((c) => (
                    <Link key={c.categoryId} to={`/products?categoryId=${c.categoryId}`}><b>{c.rank}</b>{c.name}</Link>
                  ))}
                </div>
              </div>
            )}
          </section>
        )}
        <TimeSales />
        <section className="stack">
          <div className="row between">
            <h2>새로 들어온 상품</h2>
            <Link to="/products">전체 보기</Link>
          </div>
          <Loaded state={latest} empty="아직 판매 중인 상품이 없어요.">{(d) => <ProductGrid products={d.content} />}</Loaded>
        </section>
      </div>
    </>
  )
}

function TimeSales() {
  // 타임세일 응답에는 상품 번호만 있어서 상품 목록에서 찾는다.
  // 상세 API를 쓰면 인기 카테고리 조회 수가 올라가므로 쓰지 않는다.
  const sales = useLoad(async () => {
    const list = await customerApi.get('/time-sales/current')
    if (list.length === 0) return list
    const products = (await customerApi.get('/customer/products', { size: 200 })).content
    const byId = Object.fromEntries(products.map((p) => [p.id, p]))
    return list.map((s) => ({ ...s, products: s.products.filter((p) => byId[p.productId]).map((p) => ({ ...p, product: byId[p.productId] })) }))
  }, [])

  return (sales.data || []).filter((s) => s.products.length > 0).map((sale) => (
    <section key={sale.timeSaleId} className="stack">
      <div className="row between">
        <h2>{sale.name || '타임세일'}</h2>
        <span className="muted">{dateTime(sale.endAt)}까지</span>
      </div>
      <p className="note">세일 가격은 미리 보기예요. 아직 주문 금액에는 적용되지 않아요.</p>
      <div className="goods">
        {sale.products.map((p) => (
          <Link key={p.timeSaleProductId} to={`/products/${p.productId}`} className={`card ${p.remainingQuantity === 0 ? 'soldout' : ''}`}>
            <Photo src={p.product.thumbnailUrl} name={p.product.name} />
            <Price value={p.salePrice} />
            <span className="card-name">{p.product.name}</span>
            <span className="was">{won(p.product.price)}</span>
            <span className="small">{num(p.remainingQuantity)}개 남음</span>
          </Link>
        ))}
      </div>
    </section>
  ))
}
