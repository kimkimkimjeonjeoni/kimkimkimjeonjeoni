import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { adminApi } from '../../api/client'
import Chat from '../../components/Chat'
import { Btn, Confirm, Empty, Form, Loaded, Status, useAction } from '../../components/ui'
import { dateTime, INQUIRY } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export function AdminInquiry() {
  const navigate = useNavigate()
  return (
    <div className="stack narrow">
      <h1>문의 상담</h1>
      <p>문의 목록은 아직 준비 중이에요. 고객 화면에 보이는 문의 번호로 열어 주세요. 상담을 맡아야 대화를 볼 수 있어요.</p>
      <Form submit="문의 열기" fields={[{ name: 'id', label: '문의 번호', type: 'number', min: 1, required: true }]} onSubmit={({ id }) => navigate(`/admin/conversations/${id}`)} />
    </div>
  )
}

export function AdminChat() {
  const { id } = useParams()
  const [run, busy] = useAction()
  const [closing, setClosing] = useState(false)
  const room = useLoad(() => adminApi.get(`/admin/conversations/${id}`), [id])
  const act = async (action, message) => {
    await run(() => adminApi.post(`/admin/conversations/${id}/${action}`), message)
    room.reload()
  }
  // 담당자가 아니면 서버가 조회를 막으므로, 먼저 상담을 맡게 한다
  if (room.error?.status === 403) {
    return (
      <Empty action={<Btn disabled={busy} onClick={() => act('assign', '상담을 맡았어요.')}>상담 맡기</Btn>}>
        {id}번 문의의 담당자가 아니에요. 대기 중인 문의라면 맡을 수 있어요.
      </Empty>
    )
  }
  return (
    <Loaded state={room}>
      {(c) => (
        <div className="stack">
          <div className="row between">
            <div className="row"><h1>{INQUIRY[c.inquiryType]} 문의</h1><Status value={c.status} /></div>
            <div className="row">
              {c.status === 'IN_PROGRESS' && <>
                <Btn kind="plain" disabled={busy} onClick={() => act('release', '담당을 해제했어요.')}>담당 해제</Btn>
                <Btn kind="danger" onClick={() => setClosing(true)}>상담 종료</Btn>
              </>}
            </div>
          </div>
          <p className="muted">회원 {c.customerId}번{c.orderId && `, 주문 ${c.orderId}번`}, {dateTime(c.createdAt)} 시작</p>
          <Chat key={`${id}-${c.status}`} role="admin" id={id} canSend={c.status === 'IN_PROGRESS'} onSystem={room.reload} />
          {closing && (
            <Confirm title="상담 종료" action="상담 종료" danger onClose={() => setClosing(false)} onConfirm={async () => { await adminApi.post(`/admin/conversations/${id}/close`); room.reload() }}>
              종료하면 다시 열 수 없어요. 상담을 끝낼까요?
            </Confirm>
          )}
        </div>
      )}
    </Loaded>
  )
}
