import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { logout } from '../api/client'
import { ADMIN_ROLE } from '../lib/format'
import { useSession } from '../lib/hooks'
import { Btn } from './ui'

const MANAGE = ['SUPER', 'OPERATOR']
const MENU = {
  seller: [['orders', '주문 내역'], ['products', '내 상품'], ['brand', '브랜드'], ['coupons', '쿠폰']],
  admin: [
    ['sellers', '셀러 심사', MANAGE],
    ['products', '상품 심사', MANAGE],
    ['categories', '카테고리', MANAGE],
    ['coupons', '쿠폰', MANAGE],
    ['coupon-events', '선착순 쿠폰', MANAGE],
    ['time-sales', '타임세일', MANAGE],
    ['payment-issues', '결제 이슈', MANAGE],
    ['webhook-events', '결제 웹훅', MANAGE],
    ['customers', '회원'],
    ['conversations', '문의 상담'],
    ['accounts', '관리자 계정', ['SUPER']],
    ['logs', '활동 기록', ['SUPER']],
    ['me', '내 정보'],
  ],
}

export default function DeskLayout({ role }) {
  const session = useSession(role)
  const navigate = useNavigate()
  const leave = async () => {
    await logout(role)
    navigate(`/${role}/login`)
  }
  return (
    <div className="desk">
      <aside className="side">
        <div className="row between">
          <Link to="/" className="brand">김김김전전이</Link>
        </div>
        <p className="small">
          {role === 'seller' ? `셀러 센터, ${session.ownerName}님` : `${ADMIN_ROLE[session.role]}, ${session.name}님`}
        </p>
        <nav aria-label="관리 메뉴">
          {MENU[role].filter(([, , only]) => !only || only.includes(session.role)).map(([to, label]) => (
            <NavLink key={to} to={to}>{label}</NavLink>
          ))}
        </nav>
        <Btn kind="plain mini" onClick={leave}>로그아웃</Btn>
      </aside>
      <main className="desk-main"><Outlet /></main>
    </div>
  )
}
