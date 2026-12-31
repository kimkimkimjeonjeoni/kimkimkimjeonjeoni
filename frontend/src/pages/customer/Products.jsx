import { useSearchParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import { ProductGrid } from '../../components/ProductCard'
import { Loaded, Pager } from '../../components/ui'
import { flatCategories, num } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

const SORTS = [['id,desc', '최신순'], ['likeCount,desc', '인기순'], ['price,asc', '낮은 가격순'], ['price,desc', '높은 가격순']]

export default function Products() {
  const [params, setParams] = useSearchParams()
  const q = Object.fromEntries(params)
  const sort = q.sort || 'id,desc'

  const categories = useLoad(() => customerApi.get('/customer/categories'), [])
  const brands = useLoad(() => customerApi.get('/customer/brands', { size: 100 }), [])
  const list = useLoad(
    () => customerApi.get(q.keyword ? '/customer/v2/products/search' : '/customer/products', { size: 20, sort, ...q }),
    [params.toString()],
  )

  const update = (changes) => {
    const next = { ...q, page: '', ...changes }
    setParams(Object.fromEntries(Object.entries(next).filter(([, v]) => v !== '' && v != null)))
  }

  const all = flatCategories(categories.data)
  const picked = all.find((c) => String(c.id) === q.categoryId)
  // 소분류를 골라도 제목과 탭은 맨 위 카테고리 기준으로 유지한다
  const has = (c) => flatCategories([c]).some((x) => String(x.id) === q.categoryId)
  const root = (categories.data || []).find(has)
  const tabs = [[root?.id ?? '', '전체'], ...(root ? root.children || [] : categories.data || []).map((c) => [c.id, c.name, has(c)])]
  const title = q.keyword ? `‘${q.keyword}’ 검색 결과` : root?.name || picked?.name || '전체 상품'

  return (
    <div className="stack">
      <div className="cat-head">
        <h1>{title}</h1>
        {list.data && <strong>{num(list.data.totalElements)}개 상품</strong>}
      </div>
      {!q.keyword && (
        <nav className="cat-tabs" aria-label="세부 분류">
          {tabs.map(([id, name, active], i) => {
            const on = i === 0 ? !tabs.some((t) => t[2]) : active
            return <button key={id} type="button" aria-pressed={on} onClick={() => update({ categoryId: String(id) })}>{name}</button>
          })}
        </nav>
      )}
      {q.keyword && (
        <form
          key={params.toString()}
          className="panel form-grid"
          onSubmit={(e) => {
            e.preventDefault()
            update(Object.fromEntries(new FormData(e.target)))
          }}
        >
          <label className="field">
            <span>카테고리</span>
            <select name="categoryId" defaultValue={q.categoryId || ''}>
              <option value="">전체</option>
              {all.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </label>
          <label className="field">
            <span>브랜드</span>
            <select name="brandId" defaultValue={q.brandId || ''}>
              <option value="">전체</option>
              {(brands.data?.content || []).map((b) => <option key={b.brandId} value={b.brandId}>{b.name}</option>)}
            </select>
          </label>
          <label className="field"><span>최저 가격</span><input name="minPrice" type="number" min="0" defaultValue={q.minPrice} /></label>
          <label className="field"><span>최고 가격</span><input name="maxPrice" type="number" min="0" defaultValue={q.maxPrice} /></label>
          <button className="btn" style={{ alignSelf: 'end' }}>조건 적용</button>
        </form>
      )}
      <select className="sort" aria-label="정렬" value={sort} onChange={(e) => update({ sort: e.target.value })}>
        {SORTS.map(([v, name]) => <option key={v} value={v}>{name}</option>)}
      </select>
      <Loaded state={list} empty={q.keyword ? '맞는 상품이 없어요. 다른 검색어나 조건으로 찾아보세요.' : '아직 판매 중인 상품이 없어요.'}>
        {(d) => (
          <>
            <ProductGrid products={d.content} />
            <Pager data={d} onPage={(page) => update({ page })} />
          </>
        )}
      </Loaded>
    </div>
  )
}
