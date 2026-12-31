import { useEffect } from 'react'
import { Link, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import CustomerLayout from './components/CustomerLayout'
import DeskLayout from './components/DeskLayout'
import { StompProvider } from './components/StompProvider'
import { Empty } from './components/ui'
import { useSession } from './lib/hooks'
import { Login, Signup } from './pages/auth/Auth'
import Home from './pages/customer/Home'
import Products from './pages/customer/Products'
import ProductDetail from './pages/customer/ProductDetail'
import { BrandDetail, Brands } from './pages/customer/Brands'
import Cart from './pages/customer/Cart'
import Checkout from './pages/customer/Checkout'
import OrderComplete from './pages/customer/OrderComplete'
import { OrderDetail, Orders } from './pages/customer/Orders'
import { ClaimDetail, ClaimRequest, Claims } from './pages/customer/Claims'
import { CouponEvents, MyCoupons } from './pages/customer/Coupons'
import { MyLayout, MyProfile, MyReviews } from './pages/customer/My'
import { SellerBrand, SellerCoupons, SellerProducts } from './pages/seller/Seller'
import { SellerOrders } from './pages/seller/Orders'
import { SellerClaims } from './pages/seller/Claims'
import { SellerMe, SellerPassword, SellerSales } from './pages/seller/Account'
import { AdminCategories, AdminProducts, AdminSellers } from './pages/admin/Catalog'
import { AdminAccounts, AdminCustomers, AdminLogs, AdminMe } from './pages/admin/People'
import { AdminCouponEvents, AdminCoupons, AdminTimeSales } from './pages/admin/Promotions'
import { AdminChat, AdminInquiry } from './pages/admin/Inquiry'
import { AdminPayments } from './pages/admin/Payments'

const LOGIN = { customer: '/login', seller: '/seller/login', admin: '/admin/login' }

function Guard({ role, only, children }) {
  const session = useSession(role)
  const { pathname, search } = useLocation()
  if (!session) return <Navigate to={LOGIN[role]} replace state={{ from: pathname + search }} />
  if (only && !only.includes(session.role)) return <Empty>이 메뉴를 볼 수 있는 권한이 없어요.</Empty>
  return children
}

const mine = (page) => <Guard role="customer">{page}</Guard>
const manage = (page) => <Guard role="admin" only={['SUPER', 'OPERATOR']}>{page}</Guard>
const root = (page) => <Guard role="admin" only={['SUPER']}>{page}</Guard>

function AdminIndex() {
  const session = useSession('admin')
  return <Navigate to={session?.role === 'CS' ? 'conversations' : 'sellers'} replace />
}

export default function App() {
  const { pathname } = useLocation()
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])
  return (
    <Routes>
      <Route element={<StompProvider role="customer"><CustomerLayout /></StompProvider>}>
        <Route index element={<Home />} />
        <Route path="login" element={<Login role="customer" />} />
        <Route path="signup" element={<Signup role="customer" />} />
        <Route path="seller/login" element={<Login role="seller" />} />
        <Route path="seller/signup" element={<Signup role="seller" />} />
        <Route path="seller/password" element={<SellerPassword />} />
        <Route path="admin/login" element={<Login role="admin" />} />
        <Route path="products" element={<Products />} />
        <Route path="products/:id" element={<ProductDetail />} />
        <Route path="brands" element={<Brands />} />
        <Route path="brands/:id" element={<BrandDetail />} />
        <Route path="coupons" element={<CouponEvents />} />
        <Route path="cart" element={mine(<Cart />)} />
        <Route path="checkout" element={mine(<Checkout />)} />
        <Route path="order/complete" element={mine(<OrderComplete />)} />
        <Route path="my" element={mine(<MyLayout />)}>
          <Route index element={<MyProfile />} />
          <Route path="orders" element={<Orders />} />
          <Route path="orders/:id" element={<OrderDetail />} />
          <Route path="orders/:id/claim" element={<ClaimRequest />} />
          <Route path="claims" element={<Claims />} />
          <Route path="claims/:id" element={<ClaimDetail />} />
          <Route path="coupons" element={<MyCoupons />} />
          <Route path="reviews" element={<MyReviews />} />
        </Route>
        <Route path="*" element={<Empty action={<Link className="btn" to="/">첫 화면으로 가기</Link>}>없는 페이지예요.</Empty>} />
      </Route>
      <Route path="seller" element={<Guard role="seller"><DeskLayout role="seller" /></Guard>}>
        <Route index element={<Navigate to="products" replace />} />
        <Route path="products" element={<SellerProducts />} />
        <Route path="brand" element={<SellerBrand />} />
        <Route path="coupons" element={<SellerCoupons />} />
        <Route path="orders" element={<SellerOrders />} />
        <Route path="orders/returns" element={<SellerClaims />} />
        <Route path="sales" element={<SellerSales />} />
        <Route path="me" element={<SellerMe />} />
      </Route>
      <Route path="admin" element={<Guard role="admin"><StompProvider role="admin"><DeskLayout role="admin" /></StompProvider></Guard>}>
        <Route index element={<AdminIndex />} />
        <Route path="sellers" element={manage(<AdminSellers />)} />
        <Route path="products" element={manage(<AdminProducts />)} />
        <Route path="categories" element={manage(<AdminCategories />)} />
        <Route path="coupons" element={manage(<AdminCoupons />)} />
        <Route path="coupon-events" element={manage(<AdminCouponEvents />)} />
        <Route path="time-sales" element={manage(<AdminTimeSales />)} />
        <Route path="payments" element={manage(<AdminPayments />)} />
        <Route path="webhook-events" element={<Navigate to="/admin/payments" replace />} />
        <Route path="customers" element={<AdminCustomers />} />
        <Route path="conversations" element={<AdminInquiry />} />
        <Route path="conversations/:id" element={<AdminChat />} />
        <Route path="accounts" element={root(<AdminAccounts />)} />
        <Route path="logs" element={root(<AdminLogs />)} />
        <Route path="me" element={<AdminMe />} />
      </Route>
    </Routes>
  )
}
