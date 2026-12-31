import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { getSession, sellerApi, setSession } from '../../api/client'
import { Form, Loaded, Table, Tabs, useToast } from '../../components/ui'
import * as f from '../../lib/fields'
import { num, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

const PERIODS = [['DAILY', '일별'], ['WEEKLY', '주별'], ['MONTHLY', '월별']]
// sv-SE 형식은 현지 시각 기준 YYYY-MM-DD
const day = (ago = 0) => new Date(Date.now() - ago * 86400000).toLocaleDateString('sv-SE')

export function SellerSales() {
  const [period, setPeriod] = useState('DAILY')
  const [range, setRange] = useState(() => ({ from: day(29), to: day() }))
  const sales = useLoad(() => sellerApi.get('/seller/sales', { period, ...range }), [period, range])
  const pick = (name) => (e) => e.target.value && setRange({ ...range, [name]: e.target.value })
  return (
    <div className="stack">
      <h1>매출</h1>
      <Tabs options={PERIODS} value={period} onChange={setPeriod} />
      <div className="form-grid">
        <label className="field"><span>시작일</span><input type="date" value={range.from} max={range.to} onChange={pick('from')} /></label>
        <label className="field"><span>종료일</span><input type="date" value={range.to} min={range.from} onChange={pick('to')} /></label>
      </div>
      <Loaded state={sales}>
        {(d) => (
          <>
            <p>결제 완료일 기준 합계 <strong>{won(d.totalSalesAmount)}</strong></p>
            {d.items.length === 0 ? <p className="muted">이 기간에는 매출이 없어요.</p> : (
              <Table rows={d.items} rowKey="label" columns={[
                [period === 'WEEKLY' ? '주 시작일' : '기간', (i) => i.label],
                ['판매 건수', (i) => num(i.orderCount)],
                ['매출', (i) => won(i.salesAmount)],
                ['환불', (i) => won(i.refundAmount)],
              ]} />
            )}
          </>
        )}
      </Loaded>
    </div>
  )
}

const PROFILE = [
  f.email,
  { name: 'ownerName', label: '대표자 이름', required: true, maxLength: 30 },
  f.phone('ownerPhone', '대표자 전화번호'),
  { name: 'businessAddress', label: '사업장 주소', required: true, maxLength: 255 },
]

export function SellerMe() {
  const toast = useToast()
  const me = useLoad(() => sellerApi.get('/seller/me'), [])
  return (
    <Loaded state={me}>
      {(p) => (
        <div className="narrow stack">
          <h1>내 정보</h1>
          <dl className="facts">
            <dt>아이디</dt><dd>{p.loginId}</dd>
            <dt>브랜드</dt><dd>{p.brandName || '아직 없어요'}</dd>
          </dl>
          <Form
            submit="저장하기"
            fields={PROFILE}
            initial={p}
            onSubmit={async (v) => {
              const saved = await sellerApi.patch('/seller/me', v)
              // 사이드바의 이름도 바로 바뀌도록 로그인 정보를 갱신한다
              setSession('seller', { ...getSession('seller'), ownerName: saved.ownerName })
              toast('저장했어요.')
              me.reload()
            }}
          />
          <Link to="/seller/password">비밀번호 바꾸기</Link>
        </div>
      )}
    </Loaded>
  )
}

export function SellerPassword() {
  const navigate = useNavigate()
  const toast = useToast()
  const [token, setToken] = useState(null)
  return (
    <div className="narrow stack">
      <h1>셀러 비밀번호 바꾸기</h1>
      {token ? (
        <>
          <p className="note">10분 안에 새 비밀번호를 저장해 주세요.</p>
          <Form
            key="change"
            submit="비밀번호 저장"
            fields={[f.newPassword('newPassword', '새 비밀번호')]}
            onSubmit={async (v) => {
              await sellerApi.patch('/seller/auth/password', { ...v, resetToken: token })
              setSession('seller', null)
              toast('비밀번호를 바꿨어요. 다시 로그인해 주세요.')
              navigate('/seller/login')
            }}
          />
          {/* 토큰은 한 번만 쓸 수 있어 만료되면 본인 확인부터 다시 한다 */}
          <button type="button" className="link small" onClick={() => setToken(null)}>본인 확인 다시 하기</button>
        </>
      ) : (
        <Form
          key="verify"
          submit="본인 확인"
          fields={[
            { name: 'businessNumber', label: '사업자등록번호', required: true, pattern: '[0-9]{3}-[0-9]{2}-[0-9]{5}', title: '123-45-67890 형식', placeholder: '123-45-67890' },
            { name: 'loginId', label: '아이디', required: true, autoComplete: 'username' },
            f.phone('ownerPhone', '대표자 전화번호'),
          ]}
          onSubmit={async (v) => setToken((await sellerApi.post('/seller/auth/password/verify', v)).resetToken)}
        />
      )}
    </div>
  )
}
