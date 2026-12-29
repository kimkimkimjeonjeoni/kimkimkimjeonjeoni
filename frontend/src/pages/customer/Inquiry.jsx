import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { customerApi } from '../../api/client'
import Chat from '../../components/Chat'
import { Form, Loaded, Status } from '../../components/ui'
import { INQUIRY } from '../../lib/format'
import { useLoad } from '../../lib/hooks'

export function NewInquiry() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const orders = useLoad(() => customerApi.get('/customer/orders', { size: 20 }), [])
  return (
    <div className="stack narrow">
      <h1>문의하기</h1>
      <Loaded state={orders}>
        {(d) => (
          <Form
            submit="문의 시작하기"
            initial={{ orderId: params.get('orderId') || '' }}
            fields={[
              { name: 'inquiryType', label: '문의 유형', type: 'select', required: true, options: Object.entries(INQUIRY) },
              { name: 'orderId', label: '관련 주문', type: 'select', asNumber: true, options: d.content.map((o) => [o.orderId, o.orderName]) },
              { name: 'content', label: '문의 내용', type: 'textarea', required: true, maxLength: 1000 },
            ]}
            onSubmit={async (v) => {
              const c = await customerApi.post('/customer/conversations', v)
              navigate(`/my/inquiry/${c.id}`)
            }}
          />
        )}
      </Loaded>
    </div>
  )
}

export function CustomerChat() {
  const { id } = useParams()
  const room = useLoad(() => customerApi.get(`/customer/conversations/${id}`), [id])
  return (
    <Loaded state={room}>
      {(c) => (
        <div className="stack">
          <div className="row"><h1>{INQUIRY[c.inquiryType]} 문의</h1><Status value={c.status} /></div>
          <p className="muted">문의 번호 {c.id}. 문의 목록은 아직 준비 중이라, 이 주소로 다시 들어올 수 있어요.</p>
          <Chat key={id} role="customer" id={id} canSend={c.status !== 'CLOSED'} onSystem={room.reload} />
        </div>
      )}
    </Loaded>
  )
}
