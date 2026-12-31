import { createContext, useContext, useEffect, useMemo, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { getSession, reissue } from '../api/client'
import { useSession } from '../lib/hooks'
import { useToast } from './ui'

const AUTHENTICATION_FAILED = 4001 // 토큰 만료, 계정 비활성으로 서버가 세션을 끊은 경우

const StompContext = createContext(null)
export const useStomp = () => useContext(StompContext)

// 로그인한 동안 웹소켓 연결 하나를 유지하고, ACK 큐는 여기서 한 번만 구독한다
export function StompProvider({ role, children }) {
  const loggedIn = useSession(role) !== null
  const toast = useToast()
  const [connected, setConnected] = useState(false)
  const client = useRef(null)
  const ackListeners = useRef(new Set())

  useEffect(() => {
    if (!loggedIn) return
    let needReissue = false
    let reissued = false // 재발급한 토큰으로 아직 연결에 성공하지 못한 상태
    let handshaking = false // CONNECT를 보내고 아직 CONNECTED를 못 받은 상태
    const stomp = new Client({
      brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
      reconnectDelay: 4000,
      // 재발급이 필요하면 토큰을 재발급받고 다시 연결한다. 재발급에 실패하면 세션이 지워져 연결도 정리된다
      beforeConnect: async () => {
        if (needReissue) {
          needReissue = false
          try {
            if (!(await reissue(role))) return stomp.deactivate()
            reissued = true
          } catch {
            needReissue = true // 서버 오류면 다음 재연결 때 다시 시도
          }
        }
        handshaking = true
        stomp.connectHeaders = { Authorization: getSession(role)?.accessToken }
      },
      onConnect: () => {
        handshaking = false
        reissued = false
        stomp.subscribe('/user/queue/ack', (frame) => {
          const ack = JSON.parse(frame.body)
          ackListeners.current.forEach((listener) => listener(ack))
        })
        setConnected(true)
      },
      onWebSocketClose: (event) => {
        setConnected(false)
        if (event.code === AUTHENTICATION_FAILED) needReissue = true
      },
      onStompError: (frame) => {
        // CONNECT 거부: 처음엔 토큰 만료일 수 있어 재발급, 새 토큰으로도 거부되면 계정 문제라 재연결을 멈춘다
        if (handshaking) {
          if (reissued) {
            stomp.deactivate()
            toast('계정 상태 때문에 채팅에 연결할 수 없어요.', true)
          } else {
            needReissue = true
          }
          return
        }
        toast(frame.headers.message || '채팅 연결에 문제가 생겼어요.', true)
      },
    })
    client.current = stomp
    stomp.activate()
    return () => {
      client.current = null
      setConnected(false)
      stomp.deactivate()
    }
  }, [role, loggedIn, toast])

  // connected가 true일 때만 subscribe, publish를 부른다
  const value = useMemo(() => ({
    connected,
    subscribe: (destination, onMessage) => {
      const subscription = client.current.subscribe(destination, (frame) => onMessage(JSON.parse(frame.body)))
      return () => client.current?.connected && subscription.unsubscribe()
    },
    publish: (destination, body) => client.current.publish({
      destination,
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
    }),
    onAck: (listener) => {
      ackListeners.current.add(listener)
      return () => ackListeners.current.delete(listener)
    },
  }), [connected])

  return <StompContext.Provider value={value}>{children}</StompContext.Provider>
}
