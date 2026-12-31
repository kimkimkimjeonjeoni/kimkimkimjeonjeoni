import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { customerApi, logout } from '../api/client'
import { useLoad, useSession } from '../lib/hooks'
import InquiryWidget from './InquiryWidget'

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
          <Link to="/" className="brand">김김김전전이</Link>
          <form className="search" role="search" onSubmit={search}>
            <input className="input" type="search" maxLength={100} aria-label="상품 검색" placeholder="어떤 상품을 찾으세요?" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
            <button className="btn">검색</button>
          </form>
          <nav className="nav" aria-label="내 메뉴">
            {session ? (
              <>
                <Link to="/cart">장바구니</Link>
                <Link to="/my">마이페이지</Link>
                <button type="button" className="link" onClick={() => logout('customer').then(() => navigate('/'))}>로그아웃</button>
              </>
            ) : (
              <>
                <Link to="/login">로그인</Link>
                <Link to="/signup">회원가입</Link>
              </>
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
          <span>김김김전전이</span>
          <Link to="/seller">셀러 센터</Link>
          <Link to="/admin">관리자</Link>
        </div>
      </footer>
      {session && <InquiryWidget />}
    </>
  )
}
