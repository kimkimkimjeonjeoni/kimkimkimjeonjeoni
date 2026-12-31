import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { apiFor, login } from '../../api/client'
import { Form, useToast } from '../../components/ui'
import * as f from '../../lib/fields'
import { useSession } from '../../lib/hooks'

const TITLE = { customer: '로그인', seller: '셀러 센터 로그인', admin: '관리자 로그인' }
const HOME = { customer: '/', seller: '/seller', admin: '/admin' }

export function Login({ role }) {
  const session = useSession(role)
  const { state } = useLocation()
  if (session) return <Navigate to={state?.from || HOME[role]} replace />
  return (
    <div className="narrow stack">
      <h1>{TITLE[role]}</h1>
      <Form
        key={role}
        submit="로그인"
        fields={[
          { name: 'loginId', label: '아이디', required: true, autoComplete: 'username' },
          { name: 'password', label: '비밀번호', type: 'password', required: true, autoComplete: 'current-password' },
        ]}
        onSubmit={(v) => login(role, v.loginId, v.password)}
      />
      {role === 'customer' && <p>아직 회원이 아니신가요? <Link to="/signup">회원가입</Link></p>}
      {role === 'seller' && <p>입점하고 싶으신가요? <Link to="/seller/signup">셀러 신청</Link></p>}
      {role === 'seller' && <p><Link to="/seller/password">비밀번호를 잊으셨나요?</Link></p>}
    </div>
  )
}

const SIGNUP = {
  customer: [
    f.loginId,
    f.newPassword(),
    { name: 'nickname', label: '닉네임', required: true, pattern: '[가-힣a-zA-Z]{1,8}', title: '한글과 영문 8자 이하', hint: '한글과 영문 8자 이하' },
    f.email,
    f.phone(),
    { name: 'address', label: '배송지', maxLength: 255, autoComplete: 'street-address' },
  ],
  seller: [
    f.loginId,
    f.newPassword(),
    f.email,
    { name: 'businessNumber', label: '사업자등록번호', required: true, pattern: '[0-9]{3}-[0-9]{2}-[0-9]{5}', title: '123-45-67890 형식', placeholder: '123-45-67890' },
    { name: 'ownerName', label: '대표자 이름', required: true, maxLength: 30 },
    f.phone('ownerPhone', '대표자 전화번호'),
    { name: 'businessAddress', label: '사업장 주소', required: true, maxLength: 255 },
  ],
}

export function Signup({ role }) {
  const navigate = useNavigate()
  const toast = useToast()
  const seller = role === 'seller'
  return (
    <div className="narrow stack">
      <h1>{seller ? '셀러 신청' : '회원가입'}</h1>
      {seller && <p className="note">관리자가 승인하면 로그인할 수 있어요.</p>}
      <Form
        key={role}
        submit={seller ? '셀러 신청하기' : '가입하기'}
        fields={SIGNUP[role]}
        onSubmit={async (v) => {
          await apiFor(role).post(`/${role}/auth/signup`, v)
          toast(seller ? '신청했어요. 승인되면 로그인해 주세요.' : '가입했어요. 로그인해 주세요.')
          navigate(seller ? '/seller/login' : '/login')
        }}
      />
    </div>
  )
}
