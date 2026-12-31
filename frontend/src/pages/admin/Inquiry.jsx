import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { adminApi } from '../../api/client'
import Chat, { useConversation } from '../../components/Chat'
import InquiryRow from '../../components/InquiryRow'
import { Btn, Confirm, Loaded, Pager, Status, Tabs, useAction } from '../../components/ui'
import { dateTime, GRADE, INQUIRY } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export function AdminInquiry() {
  const navigate = useNavigate()
  const [assigning, setAssigning] = useState(null) // 맡으려는 대기 문의
  const [query, setQuery] = useState({ status: 'WAITING', page: 0 })
  const list = useLoad(() => adminApi.get('/admin/conversations', query), [query])
  const counts = useLoad(() => adminApi.get('/admin/conversations/counts'), [])
  const n = counts.data

  const tabs = [
    ['WAITING', `대기 ${n?.waitingCount ?? ''}`],
    ['IN_PROGRESS', `상담 중 ${n?.inProgressCount ?? ''}${n?.unreadCount ? ` · 안 읽음 ${n.unreadCount}` : ''}`],
    ['CLOSED', '종료'],
  ]

  return (
    <div className="stack">
      <h1>문의 상담</h1>
      <Tabs options={tabs} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={list} empty="문의가 없어요.">
        {(d) => (
          <>
            <div className="inquiry-list">
              {d.content.map((c) => (
                // 대기 중은 담당 전이라 읽음 점을 숨기고, 맡은 다음에 채팅방으로 들어간다 (담당이 아니면 구독할 수 없음)
                c.status === 'WAITING'
                  ? <InquiryRow key={c.id} c={c} showId showUnread={false} action={<Btn kind="mini" onClick={() => setAssigning(c)}>상담 맡기</Btn>} />
                  : <InquiryRow key={c.id} c={c} showId to={`/admin/conversations/${c.id}`} />
              ))}
            </div>
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {assigning && (
        <Confirm title="상담 맡기" action="상담 맡기" onClose={() => setAssigning(null)} onConfirm={async () => { await adminApi.post(`/admin/conversations/${assigning.id}/assign`); navigate(`/admin/conversations/${assigning.id}`) }}>
          {assigning.id}번 문의를 맡을까요?
        </Confirm>
      )}
    </div>
  )
}

// 다른 방으로 이동하면 상태를 새로 시작하도록 id로 key를 준다
export function AdminChat() {
  const { id } = useParams()
  return <AdminChatRoom key={id} id={id} />
}

function AdminChatRoom({ id }) {
  const navigate = useNavigate()
  const [run, busy] = useAction()
  const [closing, setClosing] = useState(false)
  const chat = useConversation('admin', id)
  // 담당을 해제하면 이 방을 구독할 수 없으므로 목록으로 나간다
  const release = async () => {
    if (await run(() => adminApi.post(`/admin/conversations/${id}/release`), '담당을 해제했어요.')) navigate('/admin/conversations')
  }
  return (
    <Loaded state={chat.room}>
      {(c) => (
        <div className="stack">
          <div className="row between">
            <div className="row"><h1>{INQUIRY[c.inquiryType]} 문의</h1><Status value={c.status} /></div>
            <div className="row">
              {c.status === 'IN_PROGRESS' && <>
                <Btn kind="plain" disabled={busy} onClick={release}>담당 해제</Btn>
                <Btn kind="danger" onClick={() => setClosing(true)}>상담 종료</Btn>
              </>}
            </div>
          </div>
          <p className="muted">{dateTime(c.createdAt)} 시작</p>
          <div className="two">
            <Chat chat={chat} canSend={c.status === 'IN_PROGRESS'} />
            <CustomerInfo id={c.customerId} orderId={c.orderId} />
          </div>
          {closing && (
            <Confirm title="상담 종료" action="상담 종료" danger onClose={() => setClosing(false)} onConfirm={async () => { await adminApi.post(`/admin/conversations/${id}/close`); chat.room.reload() }}>
              종료하면 다시 열 수 없어요. 상담을 끝낼까요?
            </Confirm>
          )}
        </div>
      )}
    </Loaded>
  )
}

// 상담 중인 고객 정보 (회원 관리의 회원 상세와 같은 API)
function CustomerInfo({ id, orderId }) {
  const customer = useLoad(() => adminApi.get(`/admin/customers/${id}`), [id])
  return (
    <section className="panel stack">
      <h2>고객 정보</h2>
      <Loaded state={customer}>
        {(u) => (
          <dl className="facts">
            <dt>아이디</dt><dd>{u.loginId}</dd>
            <dt>닉네임</dt><dd>{u.nickname}</dd>
            <dt>이메일</dt><dd>{u.email}</dd>
            <dt>전화번호</dt><dd>{u.phone}</dd>
            <dt>등급</dt><dd>{GRADE[u.grade]}</dd>
            <dt>관련 주문</dt><dd>{orderId ? `${orderId}번` : '없음'}</dd>
            {u.deletedAt && <><dt>탈퇴일</dt><dd>{dateTime(u.deletedAt)}</dd></>}
          </dl>
        )}
      </Loaded>
    </section>
  )
}
