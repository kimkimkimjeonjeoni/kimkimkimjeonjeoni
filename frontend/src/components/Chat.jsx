import { useCallback, useEffect, useRef, useState } from 'react'
import { apiFor } from '../api/client'
import { dateTime } from '../lib/format'
import { useStomp } from './StompProvider'
import { Btn, useToast } from './ui'

const ACK_TIMEOUT = 5000 // 이 시간 안에 ACK이 없으면 실패로 보고 다시 보낸다
const RETRY_DELAY = 3000
const MAX_RETRIES = 3
// 다시 보내면 성공할 수 있는 실패 ACK (동시 중복 전송으로 UK에 걸린 경우)
const RETRYABLE_ERROR_CODES = ['DUPLICATE_MESSAGE'] // ⚠️ 백엔드 에러 코드와 맞추기
const PEER_READ = { customer: 'adminLastReadMessageId', admin: 'customerLastReadMessageId' }

const merge = (old, added) => {
  const byId = new Map([...old, ...added].map((m) => [m.conversationMessageId, m]))
  return [...byId.values()].sort((a, b) => a.conversationMessageId - b.conversationMessageId)
}

// 채팅방 하나의 상태. 공용 연결로 방을 구독한 다음 상세 → 메시지 목록 순서로 조회한다
// role: customer | admin
export function useConversation(role, id) {
  const toast = useToast()
  const { connected, subscribe, publish, onAck } = useStomp()
  const [room, setRoom] = useState({ loading: true })
  const [messages, setMessages] = useState([])
  const [hasNext, setHasNext] = useState(false)
  const [liveReadId, setLiveReadId] = useState(0) // 들어온 뒤 실시간으로 받은 상대 읽음 위치
  const [sending, setSending] = useState(false)
  const pending = useRef(null) // 보내고 ACK을 기다리는 요청
  const last = useRef({}) // 같은 내용을 다시 보내면 같은 요청 번호를 쓰기 위해 기억한다
  const me = role.toUpperCase()
  const base = `/${role}/conversations/${id}`

  const reloadRoom = useCallback(async () => {
    try {
      setRoom({ data: await apiFor(role).get(base), loading: false })
    } catch (error) {
      setRoom({ error, loading: false })
    }
  }, [role, base])

  // 권한이 없는 방이면 다시 구독하지 않는다. 구독을 거부당하면 서버가 연결을 끊기 때문
  const forbidden = room.error?.status === 403

  useEffect(() => {
    if (!connected || forbidden) return
    let alive = true
    const unsubscribe = subscribe(`/topic/conversations/${id}`, ({ type, data }) => {
      // 내가 읽은 알림도 같은 토픽으로 오므로 상대 것만 반영한다
      if (type === 'CONVERSATION_READ') {
        if (data.sender !== me) setLiveReadId((old) => Math.max(old, data.lastReadMessageId))
        return
      }
      if (type !== 'CONVERSATION_NEW_MESSAGE') return
      setMessages((old) => merge(old, [data]))
      if (data.senderType === 'SYSTEM') reloadRoom() // 배정, 종료 같은 안내가 오면 상태가 바뀐 것
    })
    // 재연결 때도 다시 조회해서 끊긴 사이에 온 메시지까지 가져온다
    ;(async () => {
      await reloadRoom()
      try {
        const d = await apiFor(role).get(`${base}/messages`)
        if (!alive) return
        setMessages((old) => merge(old, d.content))
        setHasNext((prev) => prev || d.hasNext)
      } catch (e) {
        if (alive && e.status !== 403) toast(e.message, true)
      }
    })()
    return () => {
      alive = false
      unsubscribe()
    }
  }, [connected, forbidden, subscribe, id, me, role, base, reloadRoom, toast])

  // 보낸 요청의 ACK이 오면 결과를 처리한다
  useEffect(() => onAck(({ type, data }) => {
    if (data.clientRequestId === pending.current?.id) pending.current.finish(type === 'ACK_SUCCESS', data.error)
  }), [onAck])
  useEffect(() => () => clearTimeout(pending.current?.timer), [])

  // 실패하면 같은 요청 번호로 자동 재전송한다. 성공 ACK이 유실돼도 서버가 중복 저장하지 않는다. 성공하면 true
  const send = (content) => new Promise((resolve) => {
    if (last.current.content !== content || last.current.done) last.current = { content, id: crypto.randomUUID() }
    const request = last.current
    let retriesLeft = MAX_RETRIES

    // ACK 없음(시간 초과·연결 끊김)이거나 재시도할 수 있는 실패면 잠시 뒤 다시 보낸다
    const finish = (ok, error) => {
      clearTimeout(pending.current?.timer)
      if (!ok && retriesLeft > 0 && (!error || RETRYABLE_ERROR_CODES.includes(error.code))) {
        retriesLeft--
        pending.current = { id: request.id, finish, timer: setTimeout(publishOnce, RETRY_DELAY) }
        return
      }
      pending.current = null
      setSending(false)
      if (ok) request.done = true
      else toast(error?.message || '메시지를 보내지 못했어요. 다시 보내 주세요.', true)
      resolve(ok)
    }
    const publishOnce = () => {
      pending.current = { id: request.id, finish, timer: setTimeout(() => finish(false), ACK_TIMEOUT) }
      try {
        publish(`/app/conversations/${id}/messages`, { clientRequestId: request.id, content })
      } catch {
        finish(false) // 연결이 끊겨 보낼 수 없는 경우
      }
    }
    setSending(true)
    publishOnce()
  })

  const older = async () => {
    try {
      const d = await apiFor(role).get(`${base}/messages`, { before: messages[0].conversationMessageId })
      setMessages((old) => merge(old, d.content))
      setHasNext(d.hasNext)
    } catch (e) {
      toast(e.message, true)
    }
  }

  // 화면에 보인 마지막 메시지까지 읽음 처리. 실패해도 대화에는 지장이 없어 알리지 않는다
  const lastId = messages.at(-1)?.conversationMessageId
  useEffect(() => {
    if (!lastId) return
    apiFor(role).post(`${base}/read`, { lastReadMessageId: lastId }).catch(() => {})
  }, [role, base, lastId])

  return {
    room: { ...room, reload: reloadRoom }, // Loaded에 그대로 넘길 수 있는 모양
    messages,
    hasNext,
    older,
    send,
    sending,
    ready: connected,
    me,
    peerRead: Math.max(room.data?.[PEER_READ[role]] ?? 0, liveReadId),
  }
}

// 대화 화면. 상태는 useConversation 결과(chat)로 받는다
export default function Chat({ chat, canSend }) {
  const { messages, hasNext, older, send, sending, ready, me, peerRead } = chat
  const [text, setText] = useState('')
  const log = useRef()

  const lastId = messages.at(-1)?.conversationMessageId
  useEffect(() => {
    log.current?.scrollTo(0, log.current.scrollHeight)
  }, [lastId])

  const submit = async (e) => {
    e.preventDefault()
    const content = text.trim()
    if (!content || sending || !ready) return
    if (await send(content)) setText('')
  }

  return (
    <div className="chat">
      <div className="chat-log" ref={log} role="log" aria-label="문의 대화">
        {hasNext && <Btn kind="plain mini" onClick={older} style={{ alignSelf: 'center' }}>이전 메시지 보기</Btn>}
        {messages.map((m) =>
          m.senderType === 'SYSTEM' ? (
            <p key={m.conversationMessageId} className="system">{m.content}</p>
          ) : (
            <div key={m.conversationMessageId} className={`bubble-row ${m.senderType === me ? 'mine' : ''}`}>
              {/* 내 메시지만 말풍선 바깥 옆에 상대가 읽었는지 표시 */}
              {m.senderType === me && (m.conversationMessageId > peerRead
                ? <span className="read-state unread">안 읽음</span>
                : <span className="read-state">읽음</span>)}
              <div className={`bubble ${m.senderType === me ? 'mine' : ''}`}>
                {m.content}
                <time>{dateTime(m.createdAt)}</time>
              </div>
            </div>
          ),
        )}
      </div>
      {canSend ? (
        <form onSubmit={submit}>
          <input className="input" aria-label="메시지" placeholder={ready ? '메시지를 입력하세요' : '연결하고 있어요'} maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} />
          <button className="btn" disabled={!ready || sending || !text.trim()}>보내기</button>
        </form>
      ) : (
        <p className="system" style={{ padding: 12, textAlign: 'center' }}>지금은 메시지를 보낼 수 없는 상담이에요.</p>
      )}
    </div>
  )
}
