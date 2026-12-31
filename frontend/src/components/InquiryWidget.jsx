import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { customerApi } from '../api/client'
import { INQUIRY } from '../lib/format'
import { useLoad } from '../lib/hooks'
import Chat, { useConversation } from './Chat'
import InquiryRow from './InquiryRow'
import { Btn, Confirm, Form, Loaded, Status, useToast } from './ui'

// 고객 1:1 문의 위젯 (플로팅 버튼). 화면: 목록 → 채팅, 목록 → 새 문의 → 채팅
export default function InquiryWidget() {
  const [view, setView] = useState(null) // null이면 닫힘. { name: 'list' | 'new' | 'chat', id, orderId }
  const [params, setParams] = useSearchParams()
  // 위젯을 열고 닫을 때마다 다시 불러온다
  const unread = useLoad(() => customerApi.get('/customer/conversations/unread-count'), [view === null])
  const unreadCount = unread.data?.unreadCount ?? 0 // ⚠️ 응답 필드 이름을 백엔드 DTO와 맞추기

  // 주문 상세의 "이 주문 문의하기"(?inquiry=new&orderId=)로 열기
  useEffect(() => {
    if (params.get('inquiry') !== 'new') return
    setView({ name: 'new', orderId: params.get('orderId') })
    setParams((p) => {
      p.delete('inquiry')
      p.delete('orderId')
      return p
    }, { replace: true })
  }, [params, setParams])

  const openChat = (id) => setView({ name: 'chat', id })

  return (
    <>
      {view && (
        <section className="widget" aria-label="1:1 문의">
          <div className="row widget-head">
            {view.name !== 'list' && <Btn kind="plain mini" onClick={() => setView({ name: 'list' })}>목록</Btn>}
            <h2>1:1 문의</h2>
            <Btn kind="plain mini" onClick={() => setView(null)}>닫기</Btn>
          </div>
          <div className="widget-body">
            {view.name === 'list' && <InquiryList onOpen={openChat} onNew={() => setView({ name: 'new' })} />}
            {view.name === 'new' && <NewInquiry orderId={view.orderId} onCreated={openChat} />}
            {view.name === 'chat' && <InquiryChat key={view.id} id={view.id} onLeft={() => setView({ name: 'list' })} />}
          </div>
        </section>
      )}
      <button type="button" className="widget-fab" aria-expanded={view !== null} onClick={() => setView(view ? null : { name: 'list' })}>
        {view ? '닫기' : '문의'}
        {!view && unreadCount > 0 && <span className="badge" aria-label={`안 읽은 문의 ${unreadCount}개`}>{unreadCount}</span>}
      </button>
    </>
  )
}

// 내 문의 목록 (최근 메시지 순, 커서로 더 보기)
function InquiryList({ onOpen, onNew }) {
  const toast = useToast()
  const first = useLoad(() => customerApi.get('/customer/conversations'), [])
  const [more, setMore] = useState({ items: [], hasNext: null }) // "더 보기"로 이어 붙인 것

  const items = [...(first.data?.content ?? []), ...more.items]
  const hasNext = more.hasNext ?? first.data?.hasNext

  // 커서는 마지막 행의 마지막 메시지 id
  const loadMore = async () => {
    try {
      const d = await customerApi.get('/customer/conversations', { before: items.at(-1).lastMessage.id })
      setMore((m) => ({ items: [...m.items, ...d.content], hasNext: d.hasNext }))
    } catch (e) {
      toast(e.message, true)
    }
  }

  return (
    <div className="stack">
      <Btn onClick={onNew}>새 문의</Btn>
      <Loaded state={first} empty="문의 내역이 없어요.">
        {() => (
          <div className="inquiry-list">
            {items.map((c) => <InquiryRow key={c.id} c={c} onClick={() => onOpen(c.id)} />)}
            {hasNext && <Btn kind="plain" onClick={loadMore}>더 보기</Btn>}
          </div>
        )}
      </Loaded>
    </div>
  )
}

function NewInquiry({ orderId, onCreated }) {
  const orders = useLoad(() => customerApi.get('/customer/orders', { size: 20 }), [])
  return (
    <Loaded state={orders}>
      {(d) => (
        <Form
          submit="문의 시작하기"
          initial={{ orderId: orderId || '' }}
          fields={[
            { name: 'inquiryType', label: '문의 유형', type: 'select', required: true, options: Object.entries(INQUIRY) },
            { name: 'orderId', label: '관련 주문', type: 'select', asNumber: true, options: d.content.map((o) => [o.orderId, o.orderName]) },
            { name: 'content', label: '문의 내용', type: 'textarea', required: true, maxLength: 1000 },
          ]}
          onSubmit={async (v) => {
            const c = await customerApi.post('/customer/conversations', v)
            onCreated(c.id)
          }}
        />
      )}
    </Loaded>
  )
}

function InquiryChat({ id, onLeft }) {
  const chat = useConversation('customer', id)
  const [leaving, setLeaving] = useState(false)
  return (
    <Loaded state={chat.room}>
      {(c) => (
        <div className="stack">
          <div className="row">
            <strong>{INQUIRY[c.inquiryType]} 문의</strong><Status value={c.status} />
            <Btn kind="plain mini" style={{ marginLeft: 'auto' }} onClick={() => setLeaving(true)}>나가기</Btn>
          </div>
          <Chat chat={chat} canSend={c.status !== 'CLOSED'} />
          {leaving && (
            <Confirm title="문의 나가기" action="나가기" danger onClose={() => setLeaving(false)} onConfirm={async () => { await customerApi.post(`/customer/conversations/${id}/leave`); onLeft() }}>
              나가면 상담이 종료되고 더 이상 메시지를 보낼 수 없어요. 나갈까요?
            </Confirm>
          )}
        </div>
      )}
    </Loaded>
  )
}
