import { useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { apiFor, getSession } from '../api/client'
import { dateTime } from '../lib/format'
import { Btn, useToast } from './ui'

const merge = (old, added) => {
  const byId = new Map([...old, ...added].map((m) => [m.conversationMessageId, m]))
  return [...byId.values()].sort((a, b) => a.conversationMessageId - b.conversationMessageId)
}

// role: customer | admin. onSystem은 배정, 종료 같은 안내 메시지가 왔을 때 부른다
export default function Chat({ role, id, canSend, onSystem }) {
  const toast = useToast()
  const [messages, setMessages] = useState([])
  const [hasNext, setHasNext] = useState(false)
  const [ready, setReady] = useState(false)
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  const client = useRef()
  const pending = useRef(null)
  const log = useRef()
  const system = useRef(onSystem)
  system.current = onSystem
  const path = `/${role}/conversations/${id}/messages`

  useEffect(() => {
    let alive = true
    const load = async () => {
      try {
        const d = await apiFor(role).get(path)
        if (!alive) return
        setMessages((old) => merge(old, d.content))
        setHasNext((prev) => prev || d.hasNext)
      } catch (e) {
        if (alive) toast(e.message, true)
      }
    }
    const settle = (ok, message) => {
      if (!pending.current) return
      clearTimeout(pending.current.timer)
      pending.current = null
      setSending(false)
      if (ok) setText('')
      else toast(message || '메시지를 보내지 못했어요. 다시 보내 주세요.', true)
    }
    const stomp = new Client({
      brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
      reconnectDelay: 4000,
      beforeConnect: () => {
        stomp.connectHeaders = { Authorization: getSession(role)?.accessToken }
      },
      onConnect: () => {
        stomp.subscribe('/user/queue/ack', (frame) => {
          const { type, data } = JSON.parse(frame.body)
          if (data.clientRequestId === pending.current?.id) settle(type === 'ACK_SUCCESS', data.error?.message)
        })
        stomp.subscribe(`/topic/conversations/${id}`, (frame) => {
          const { type, data } = JSON.parse(frame.body)
          if (type !== 'CONVERSATION_NEW_MESSAGE') return
          setMessages((old) => merge(old, [data]))
          if (data.senderType === 'SYSTEM') system.current?.()
        })
        setReady(true)
        load() // 연결이 끊긴 사이에 온 메시지까지 다시 가져온다
      },
      onWebSocketClose: () => alive && setReady(false),
    })
    client.current = { stomp, settle }
    load()
    stomp.activate()
    return () => {
      alive = false
      clearTimeout(pending.current?.timer)
      pending.current = null
      stomp.deactivate()
    }
  }, [role, id, path, toast])

  const lastId = messages.at(-1)?.conversationMessageId
  useEffect(() => {
    log.current?.scrollTo(0, log.current.scrollHeight)
  }, [lastId])

  const older = async () => {
    try {
      const d = await apiFor(role).get(path, { before: messages[0].conversationMessageId })
      setMessages((old) => merge(old, d.content))
      setHasNext(d.hasNext)
    } catch (e) {
      toast(e.message, true)
    }
  }

  // 응답이 없어서 다시 보낼 때는 같은 요청 번호를 써서 두 번 저장되지 않게 한다
  const last = useRef({})
  const send = (e) => {
    e.preventDefault()
    const content = text.trim()
    if (!content || sending || !ready) return
    if (last.current.content !== content || last.current.done) last.current = { content, id: crypto.randomUUID() }
    const request = last.current
    setSending(true)
    pending.current = { id: request.id, timer: setTimeout(() => client.current.settle(false), 8000) }
    client.current.stomp.publish({
      destination: `/app/conversations/${id}/messages`,
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ clientRequestId: request.id, content }),
    })
  }
  useEffect(() => {
    if (text === '') last.current.done = true
  }, [text])

  const me = role.toUpperCase()
  return (
    <div className="chat">
      <div className="chat-log" ref={log} role="log" aria-label="문의 대화">
        {hasNext && <Btn kind="plain mini" onClick={older} style={{ alignSelf: 'center' }}>이전 메시지 보기</Btn>}
        {messages.map((m) =>
          m.senderType === 'SYSTEM' ? (
            <p key={m.conversationMessageId} className="system">{m.content}</p>
          ) : (
            <div key={m.conversationMessageId} className={`bubble ${m.senderType === me ? 'mine' : ''}`}>
              {m.content}
              <time>{dateTime(m.createdAt)}</time>
            </div>
          ),
        )}
      </div>
      {canSend ? (
        <form onSubmit={send}>
          <input className="input" aria-label="메시지" placeholder={ready ? '메시지를 입력하세요' : '연결하고 있어요'} maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} />
          <button className="btn" disabled={!ready || sending || !text.trim()}>보내기</button>
        </form>
      ) : (
        <p className="system" style={{ padding: 12, textAlign: 'center' }}>지금은 메시지를 보낼 수 없는 상담이에요.</p>
      )}
    </div>
  )
}
