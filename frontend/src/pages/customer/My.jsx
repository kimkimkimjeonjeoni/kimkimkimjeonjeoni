import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { customerApi, setSession } from '../../api/client'
import { Btn, Confirm, Form, Loaded, Modal, Pager, useToast } from '../../components/ui'
import { newPassword } from '../../lib/fields'
import { date, GRADE, won } from '../../lib/format'
import { useLoad } from '../../lib/hooks'
import { ratingField, reviewField } from './Orders'
import { Stars } from './ProductDetail'

export const MyLayout = () => (
  <div className="stack-l">
    <nav className="tabs" aria-label="마이페이지 메뉴">
      <NavLink to="/my" end>내 정보</NavLink>
      <NavLink to="/my/orders">주문 내역</NavLink>
      <NavLink to="/my/claims">취소/반품 내역</NavLink>
      <NavLink to="/my/coupons">내 쿠폰</NavLink>
      <NavLink to="/my/reviews">내 리뷰</NavLink>
      <NavLink to="/my/inquiry">문의하기</NavLink>
    </nav>
    <Outlet />
  </div>
)

const EDIT = {
  nickname: ['닉네임 바꾸기', [{ name: 'nickname', label: '새 닉네임', required: true, pattern: '[가-힣a-zA-Z]{1,8}', title: '한글과 영문 8자 이하', hint: '한글과 영문 8자 이하' }]],
  address: ['배송지 바꾸기', [{ name: 'address', label: '새 배송지', required: true, maxLength: 255 }]],
  password: ['비밀번호 바꾸기', [{ name: 'currentPassword', label: '현재 비밀번호', type: 'password', required: true }, newPassword('newPassword', '새 비밀번호')]],
}

export function MyProfile() {
  const navigate = useNavigate()
  const toast = useToast()
  const [open, setOpen] = useState(null)
  const me = useLoad(async () => {
    const [profile, grade] = await Promise.all([customerApi.get('/customer/me'), customerApi.get('/customer/me/grade')])
    return { profile, grade }
  }, [])

  const leave = (message) => {
    setSession('customer', null)
    toast(message)
    navigate('/')
  }

  return (
    <Loaded state={me}>
      {({ profile, grade }) => (
        <div className="stack">
          <h1>{profile.nickname}님</h1>
          <div className="form-grid">
            <section className="panel stack">
              <h2>{GRADE[grade.grade]} 등급</h2>
              <p>지금까지 {won(grade.totalPurchaseAmount)}을 구매했어요.</p>
              {grade.nextGrade && <p>{won(grade.amountToNextGrade)} 더 구매하면 {GRADE[grade.nextGrade]} 등급이 돼요.</p>}
              <dl className="facts">
                {grade.grades.map((g) => (
                  <div key={g.gradeId} style={{ display: 'contents' }}><dt>{GRADE[g.name]}</dt><dd>{won(g.minAmount)}부터, {g.couponName}</dd></div>
                ))}
              </dl>
            </section>
            <section className="panel stack">
              <h2>계정</h2>
              <p>아이디 {profile.loginId}</p>
              <div className="row">
                {Object.entries(EDIT).map(([k, [title]]) => <Btn key={k} kind="plain" onClick={() => setOpen(k)}>{title}</Btn>)}
              </div>
              <button type="button" className="link small" style={{ justifySelf: 'start' }} onClick={() => setOpen('leave')}>회원 탈퇴</button>
            </section>
          </div>
          {EDIT[open] && (
            <Modal title={EDIT[open][0]} onClose={() => setOpen(null)}>
              <Form
                key={open}
                submit="저장하기"
                fields={EDIT[open][1]}
                onSubmit={async (v) => {
                  await customerApi.patch(`/customer/me/${open}`, v)
                  setOpen(null)
                  if (open === 'password') return leave('비밀번호를 바꿨어요. 다시 로그인해 주세요.')
                  toast('저장했어요.')
                  me.reload()
                }}
              />
            </Modal>
          )}
          {open === 'leave' && (
            <Modal title="회원 탈퇴" onClose={() => setOpen(null)}>
              <p>탈퇴하면 이 계정으로 다시 로그인할 수 없어요.</p>
              <Form
                submit="탈퇴하기"
                fields={[{ name: 'password', label: '비밀번호', type: 'password', required: true }]}
                onSubmit={async (v) => {
                  await customerApi.del('/customer/me', v)
                  leave('탈퇴했어요.')
                }}
              />
            </Modal>
          )}
        </div>
      )}
    </Loaded>
  )
}

export function MyReviews() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState(null)
  const [removing, setRemoving] = useState(null)
  const reviews = useLoad(() => customerApi.get('/customer/reviews/me', { page }), [page])
  return (
    <div className="stack">
      <h1>내 리뷰</h1>
      <Loaded state={reviews} empty="아직 쓴 리뷰가 없어요. 구매를 확정하면 리뷰를 쓸 수 있어요.">
        {(d) => (
          <>
            <div>
              {d.content.map((r) => (
                <div key={r.id} className="line">
                  <div className="grow">
                    <p><Stars value={r.rating} /> <span className="small muted">{date(r.createdAt)}</span></p>
                    <p className="pre">{r.content}</p>
                  </div>
                  <Btn kind="plain mini" onClick={() => setEditing(r)}>고치기</Btn>
                  <Btn kind="danger mini" onClick={() => setRemoving(r)}>삭제</Btn>
                </div>
              ))}
            </div>
            <Pager data={d} onPage={setPage} />
          </>
        )}
      </Loaded>
      {editing && (
        <Modal title="리뷰 고치기" onClose={() => setEditing(null)}>
          <Form submit="저장하기" initial={editing} fields={[ratingField, reviewField]} onSubmit={async (v) => { await customerApi.patch(`/customer/reviews/${editing.id}`, v); setEditing(null); toast('리뷰를 고쳤어요.'); reviews.reload() }} />
        </Modal>
      )}
      {removing && (
        <Confirm title="리뷰 삭제" action="삭제" danger onClose={() => setRemoving(null)} onConfirm={async () => { await customerApi.del(`/customer/reviews/${removing.id}`); reviews.reload() }}>
          이 리뷰를 삭제할까요?
        </Confirm>
      )}
    </div>
  )
}
