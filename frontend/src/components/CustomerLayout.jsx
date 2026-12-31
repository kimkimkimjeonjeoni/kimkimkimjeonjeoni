import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { customerApi, logout } from '../api/client'
import { useLoad, useSession } from '../lib/hooks'
import InquiryWidget from './InquiryWidget'

const ICON = {
  my: 'M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4 21c0-4 3.500-6 8-6s8 2 8 6',
  cart: 'M5 8h14l-1 13H6zM9 8V6a3 3 0 0 1 6 0v2',
}
const Icon = ({ d }) => (
  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true"><path d={d} /></svg>
)

export default function CustomerLayout() {
  const session = useSession('customer')
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [params] = useSearchParams()
  const [keyword, setKeyword] = useState('')
  const categories = useLoad(() => customerApi.get('/customer/categories'), [])
  const current = pathname === '/products' ? params.get('categoryId') : null

  useEffect(() => setKeyword(pathname === '/products' ? params.get('keyword') || '' : ''), [pathname, params])

  const search = (e) => {
    e.preventDefault()
    if (keyword.trim()) navigate(`/products?keyword=${encodeURIComponent(keyword.trim())}`)
  }

  return (
    <>
      <header className="top">
        <div className="wrap top-in">
          <Link to="/" className="brand">KJL</Link>
          <form className="search" role="search" onSubmit={search}>
            <input className="input" type="search" maxLength={100} aria-label="상품 검색" placeholder="어떤 상품을 찾으세요?" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
            <button className="btn">검색</button>
          </form>
          <nav className="nav" aria-label="내 메뉴">
            <Link to="/my"><Icon d={ICON.my} />마이</Link>
            <Link to="/cart"><Icon d={ICON.cart} />장바구니</Link>
            {session ? (
              <button type="button" className="auth" onClick={() => logout('customer').then(() => navigate('/'))}>로그아웃</button>
            ) : (
              <Link to="/login" className="auth">로그인 / 회원가입</Link>
            )}
          </nav>
        </div>
        <nav className="wrap cats" aria-label="상품 분류">
          <NavLink to="/products" className={({ isActive }) => (isActive && pathname === '/products' && !current ? 'active' : '')}>전체 상품</NavLink>
          {(categories.data || []).map((c) => (
            <Link key={c.id} to={`/products?categoryId=${c.id}`} className={current === String(c.id) ? 'active' : ''}>{c.name}</Link>
          ))}
          <NavLink to="/brands">브랜드</NavLink>
          <NavLink to="/coupons">쿠폰 받기</NavLink>
        </nav>
      </header>
      <main>{pathname === '/' ? <Outlet /> : <div className="wrap main"><Outlet /></div>}</main>
      <footer className="foot">
        <div className="wrap row">
          <span>KJL</span>
          <Link to="/seller">셀러 센터</Link>
          <Link to="/admin">관리자</Link>
        </div>
      </footer>
      {session && <InquiryWidget />}
    </>
  )
}
