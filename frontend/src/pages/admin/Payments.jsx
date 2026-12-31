import {useEffect, useState} from 'react'
import {adminApi} from '../../api/client'
import {Btn, Form, Loaded, Modal, Pager, Table, Tabs, useAction, useToast} from '../../components/ui'
import {dateTime, won} from '../../lib/format'
import {useLoad} from '../../lib/hooks'

// [화면 이름, 색]
const WEBHOOK_STATUS = {
  CHECK_REQUIRED: ['확인 필요', 'bad'],
  FAILED: ['처리 실패', 'bad'],
  RECEIVED: ['처리 전', 'wait'],
  PROCESSED: ['반영됨', 'good'],
  IGNORED: ['반영할 내용 없음'],
}
// '' = 확인이 필요한 것 (CHECK_REQUIRED + FAILED, 서버 기본값)
const WEBHOOK_FILTER = [['', '확인 필요'], ['CHECK_REQUIRED', '외부 취소'], ['FAILED', '처리 실패'], ['RECEIVED', '처리 전'], ['PROCESSED', '반영됨'], ['IGNORED', '무시됨']]

// 자주 받는 웹훅만 우리말로 보여주고, 나머지는 PortOne 이름을 짧게 보여준다
const WEBHOOK_TYPE = {
  Paid: '결제 완료',
  Failed: '결제 실패',
  CancelledCancelled: '전체 취소',
  CancelledPartialCancelled: '부분 취소',
  CancelledCancelPending: '취소 대기',
}
const webhookType = (type) => {
  const name = type.replace('WebhookTransaction', '')
  return WEBHOOK_TYPE[name] || name
}

// 관리자가 확인할 결제를 한 화면에 모은다: 처리할 이슈가 먼저, 받은 웹훅 기록이 아래
export function AdminPayments() {
  return (
    <div className="stack-l">
      <h1>결제 점검</h1>
      <PaymentIssues/>
      <WebhookEvents/>
    </div>
  )
}

// 제목과 설명은 왼쪽, 상태 필터는 오른쪽
const SectionHead = ({title, hint, children}) => (
  <div className="section-head">
    <div>
      <h2>{title}</h2>
      <p className="small muted">{hint}</p>
    </div>
    {children}
  </div>
)

// 한 칸에 주요 내용과 보조 내용을 두 줄로
const Cell = ({main, sub}) => <>{main}{sub && <span className="sub">{sub}</span>}</>

function WebhookEvents() {
  const [query, setQuery] = useState({page: 0, status: ''})
  const events = useLoad(() => adminApi.get('/admin/webhook-events', query), [JSON.stringify(query)])
  return (
    <section className="stack">
      <SectionHead title="웹훅 기록" hint="PortOne 콘솔에서 직접 취소했거나 처리에 실패한 알림이에요.">
        <Tabs options={WEBHOOK_FILTER} value={query.status} onChange={(status) => setQuery({page: 0, status})}/>
      </SectionHead>
      <Loaded state={events} empty="해당하는 웹훅이 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="id"
              columns={[
                ['받은 시각', (e) => dateTime(e.createdAt), 'date'],
                ['알림', (e) => webhookType(e.type), 'nowrap'],
                ['결제 ID', (e) => e.portonePaymentId || '-', 'date'],
                ['상태', (e) => {
                  const [label, tone = ''] = WEBHOOK_STATUS[e.status] || [e.status]
                  return <span className={`status ${tone}`}>{label}</span>
                }],
                ['사유', (e) => e.reason, 'text'],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({...query, page})}/>
          </>
        )}
      </Loaded>
    </section>
  )
}

const ISSUE_TYPE = {AUTO_CANCEL_FAILED: '자동 취소 실패', REFUND_UNCONFIRMED: '환불 결과 미확인'}
const CLOSE_FIELDS = [
  {name: 'memo', label: '처리 내용', type: 'textarea', required: true, maxLength: 200},
  {name: 'force', label: '콘솔에서 확인했고, 취소 내역이 우리 기록과 달라도 닫을게요', type: 'checkbox'},
]

function PaymentIssues() {
  const toast = useToast()
  const [run, busy] = useAction()
  const [query, setQuery] = useState({page: 0, status: 'OPEN'})
  const [closing, setClosing] = useState(null)
  const issues = useLoad(() => adminApi.get('/admin/payment-issues', query), [JSON.stringify(query)])

  // 이슈를 처리해 지금 페이지가 비었으면 남아 있는 마지막 페이지로 이동
  useEffect(() => {
    const d = issues.data
    if (d && d.content.length === 0 && d.currentPage > 0) {
      setQuery((q) => ({...q, page: Math.max(0, d.totalPages - 1)}))
    }
  }, [issues.data])

  // 실패해도 시도 횟수가 늘거나 이슈가 닫힐 수 있어 목록을 다시 불러온다
  const retry = async (issue) => {
    await run(() => adminApi.post(`/admin/payment-issues/${issue.id}/retries`), '취소를 확인하고 이슈를 닫았어요.')
    issues.reload()
  }
  const close = async (body) => {
    await adminApi.patch(`/admin/payment-issues/${closing.id}`, {...body, status: 'RESOLVED'})
    toast('이슈를 닫았어요.')
    issues.reload()
  }
  const open = query.status === 'OPEN'
  return (
    <section className="stack">
      <SectionHead title="결제 이슈" hint="환불 결과 미확인 이슈가 열려 있으면 그 주문의 배송과 새 클레임이 막혀요.">
        <Tabs options={[['OPEN', '확인 필요'], ['RESOLVED', '처리됨']]} value={query.status}
              onChange={(status) => setQuery({page: 0, status})}/>
      </SectionHead>
      <Loaded state={issues} empty={open ? '확인할 이슈가 없어요.' : '처리한 이슈가 없어요.'}>
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="id"
              columns={[
                ['발생 시각', (i) => dateTime(i.createdAt), 'date'],
                ['종류', (i) => <Cell main={ISSUE_TYPE[i.type] || i.type} sub={i.reason}/>, 'nowrap'],
                ['결제 ID', (i) => <Cell main={i.portonePaymentId} sub={i.orderId && `주문 ${i.orderId}`}/>, 'date'],
                ['금액', (i) => won(i.amount), 'num'],
                ['최근 결과', (i) => <Cell main={i.lastError} sub={open && !i.retryable
                  ? '판매자가 반품 검수를 다시 완료해야 해요'
                  : `${i.attemptCount}번 시도, 마지막 ${dateTime(i.lastAttemptedAt)}`}/>, 'text'],
                open
                  ? ['', (i) => (
                    <div className="row end">
                      {i.retryable && <Btn kind="mini" disabled={busy} onClick={() => retry(i)}>다시 시도</Btn>}
                      <Btn kind="plain mini" disabled={busy} onClick={() => setClosing(i)}>닫기</Btn>
                    </div>
                  )]
                  : ['처리 시각', (i) => dateTime(i.resolvedAt), 'date'],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({...query, page})}/>
          </>
        )}
      </Loaded>
      {closing && (
        <Modal title="결제 이슈 닫기" onClose={() => setClosing(null)}>
          <dl className="facts">
            <dt>결제 ID</dt><dd>{closing.portonePaymentId}</dd>
            <dt>금액</dt><dd>{won(closing.amount)}</dd>
          </dl>
          <p className="note">PortOne 콘솔에서 취소 내역을 먼저 확인해 주세요. 이슈를 닫아도 환불되거나 환불 기록이 바뀌지 않아요.</p>
          <Form fields={CLOSE_FIELDS} submit="이슈 닫기" onClose={() => setClosing(null)} onSubmit={close}/>
        </Modal>
      )}
    </section>
  )
}
