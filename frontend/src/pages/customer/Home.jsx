import { Link } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Banner } from '../../components/Banner'
import { ProductCard, ProductGrid } from '../../components/ProductCard'
import { Loaded, Photo, Price } from '../../components/ui'
import { dateTime, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export default function Home() {
  const latest = useLoad(() => customerApi.get('/customer/products', { size: 12 }), [])
  const popular = useLoad(() => customerApi.get('/customer/products', { size: 4, sort: 'likeCount,desc' }), [])
  const keywords = useLoad(() => customerApi.get('/customer/search/popular-keywords'), [])

  return (
    <>
      <Banner />

      <div className="wrap main stack-l">
        {keywords.data?.length > 0 && (
          <div className="chips">
            <span className="muted">요즘 많이 찾아요</span>
            {keywords.data.map((k) => <Link key={k.rank} to={`/products?keyword=${encodeURIComponent(k.keyword)}`}>{k.keyword}</Link>)}
          </div>
        )}
        {popular.data?.content.length > 0 && (
          <section className="stack">
            <div className="row between">
              <h2>지금 가장 사랑받는 상품</h2>
              <Link to="/products">전체 보기</Link>
            </div>
            <div className="four">
              {popular.data.content.map((p, i) => <div key={p.id}><b className="rank">{i + 1}</b><ProductCard product={p} /></div>)}
            </div>
          </section>
        )}
        <TimeSales />
        <div className="band">
          <div>
            <h2>담기 전에, 쿠폰부터</h2>
            <p className="muted">브랜드 쿠폰과 플랫폼 쿠폰을 함께 쓸 수 있어요.</p>
          </div>
          <Link className="btn" to="/coupons">쿠폰 받기</Link>
        </div>
        <section className="stack">
          <div className="row between">
            <h2>방금 들어왔어요</h2>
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
