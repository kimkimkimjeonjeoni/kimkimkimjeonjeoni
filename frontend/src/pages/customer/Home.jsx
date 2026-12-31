import { useState } from 'react'
import { Link } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { Features, Hero } from '../../components/Banner'
import { ProductCard } from '../../components/ProductCard'
import { Loaded, Photo, Price, Tabs } from '../../components/ui'
import { dateTime, num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export default function Home() {
  const tree = useLoad(() => customerApi.get('/customer/categories'), [])
  const brandPage = useLoad(() => customerApi.get('/customer/brands', { size: 100 }), [])
  const tabs = [['', '전체'], ...(tree.data || []).map((c) => [String(c.id), c.name])]
  const brands = Object.fromEntries((brandPage.data?.content || []).map((b) => [b.brandId, b.name]))
  const categories = useLoad(() => customerApi.get('/customer/categories/popular'), [])
  const keywords = useLoad(() => customerApi.get('/customer/search/popular-keywords'), [])

  return (
    <>
      <Hero />

      <div className="wrap main home">
        <Ranking tabs={tabs} brands={brands} />
        <div className="pair">
          <RankList title="인기 카테고리" items={(categories.data || []).map((c) => [c.rank, c.name, `/products?categoryId=${c.categoryId}`])} />
          <RankList title="인기 검색어" items={(keywords.data || []).map((k) => [k.rank, k.keyword, `/products?keyword=${encodeURIComponent(k.keyword)}`])} />
        </div>
        <TimeSales />
        <div className="band">
          <div>
            <h2>올겨울, 더 따뜻한 가격</h2>
            <p>지금 받을 수 있는 쿠폰을 확인해 보세요.</p>
          </div>
          <Link to="/coupons">쿠폰 받기</Link>
        </div>
        <Features />
        <NewArrivals tabs={tabs} brands={brands} />
      </div>
    </>
  )
}

function RankList({ title, items }) {
  if (items.length === 0) return null
  return (
    <section>
      <h2>{title}</h2>
      <ol>
        {items.slice(0, 5).map(([rank, name, to]) => <li key={rank}><Link to={to}><b>{rank}</b>{name}</Link></li>)}
      </ol>
    </section>
  )
}

// 상품 클릭 수를 주는 API가 없어서 좋아요 순으로 매긴다
function Ranking({ tabs, brands }) {
  const [categoryId, setCategoryId] = useState('')
  const ranked = useLoad(() => customerApi.get('/customer/products', { categoryId, size: 4, sort: 'likeCount,desc' }), [categoryId])
  return (
    <section className="stack showcase">
      <h2>인기 랭킹</h2>
      <p className="muted">지금 가장 사랑받는 상품</p>
      <Tabs options={tabs} value={categoryId} onChange={setCategoryId} />
      <Loaded state={ranked} empty="아직 판매 중인 상품이 없어요.">
        {(d) => (
          <div className="four">
            {d.content.map((p, i) => <div key={p.id}><b className="no">{String(i + 1).padStart(2, '0')}</b><ProductCard product={p} brand={brands[p.brandId]} /></div>)}
          </div>
        )}
      </Loaded>
      <Link className="btn plain" style={{ justifySelf: 'center' }} to={`/products?sort=likeCount,desc&categoryId=${categoryId}`}>랭킹 더 보기</Link>
    </section>
  )
}

function NewArrivals({ tabs, brands }) {
  const [categoryId, setCategoryId] = useState('')
  const latest = useLoad(() => customerApi.get('/customer/products', { categoryId, size: 8 }), [categoryId])
  return (
    <section className="stack showcase">
      <h2>신상품</h2>
      <p className="muted">새로 들어온 상품</p>
      <Tabs options={tabs} value={categoryId} onChange={setCategoryId} />
      <Loaded state={latest} empty="아직 판매 중인 상품이 없어요.">
        {(d) => <div className="four">{d.content.map((p) => <ProductCard key={p.id} product={p} brand={brands[p.brandId]} />)}</div>}
      </Loaded>
      <Link className="btn plain" style={{ justifySelf: 'center' }} to={categoryId ? `/products?categoryId=${categoryId}` : '/products'}>전체 보기</Link>
    </section>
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
