import {useState} from 'react'
import {adminApi} from '../../api/client'
import {Btn, Form, Loaded, Modal, Pager, Status, Table, Tabs, useAction, useToast} from '../../components/ui'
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
const FILTER = [['', '확인 필요한 것'], ['CHECK_REQUIRED', '외부 취소'], ['FAILED', '처리 실패'], ['RECEIVED', '처리 전'], ['PROCESSED', '반영됨'], ['IGNORED', '무시됨']]

export function AdminWebhookEvents() {
    const [query, setQuery] = useState({page: 0, status: ''})
    const events = useLoad(() => adminApi.get('/admin/webhook-events', query), [JSON.stringify(query)])
    return (
        <div className="stack">
            <h1>결제 웹훅</h1>
            <p className="muted">PortOne 콘솔에서 직접 취소된 결제(외부 취소)와 처리에 실패한 웹훅이에요. 결제 ID로 PortOne 콘솔에서 확인해 주세요.</p>
            <Tabs options={FILTER} value={query.status} onChange={(status) => setQuery({page: 0, status})}/>
            <Loaded state={events} empty="확인할 웹훅이 없어요.">
                {(d) => (
                    <>
                        <Table
                            rows={d.content}
                            rowKey="id"
                            columns={[
                                ['받은 시각', (e) => dateTime(e.createdAt), 'date'],
                                ['이벤트', (e) => e.type],
                                ['결제 ID', (e) => e.portonePaymentId || '-'],
                                ['상태', (e) => {
                                    const [label, tone] = WEBHOOK_STATUS[e.status] || [e.status]
                                    return <Status
                                        value={tone === 'bad' ? 'REJECTED' : tone === 'good' ? 'APPROVED' : 'PENDING'}
                                        label={label}/>
                                }],
                                ['사유', (e) => e.reason && <span className="small">{e.reason}</span>],
                            ]}
                        />
                        <Pager data={d} onPage={(page) => setQuery({...query, page})}/>
                    </>
                )}
            </Loaded>
        </div>
    )
}

const ISSUE_TYPE = {AUTO_CANCEL_FAILED: '자동 취소 실패', REFUND_UNCONFIRMED: '환불 결과 미확인'}
const CLOSE_FIELDS = [
    {name: 'memo', label: '처리 내용', type: 'textarea', required: true, maxLength: 200},
    {name: 'force', label: 'PortOne 콘솔에서 확인했고, 취소 내역이 우리 기록과 달라도 닫을게요', type: 'checkbox'},
]

export function AdminPaymentIssues() {
    const toast = useToast()
    const [run, busy] = useAction()
    const [query, setQuery] = useState({page: 0, status: 'OPEN'})
    const [closing, setClosing] = useState(null)
    const issues = useLoad(() => adminApi.get('/admin/payment-issues', query), [JSON.stringify(query)])
    // 실패해도 시도 횟수가 늘거나 이슈가 닫힐 수 있어 목록을 다시 불러온다
    const retry = async (issue) => {
        await run(() => adminApi.post(`/admin/payment-issues/${issue.id}/retry`), '취소를 확인하고 이슈를 닫았어요.')
        issues.reload()
    }
    const close = async (body) => {
        await adminApi.patch(`/admin/payment-issues/${closing.id}/close`, body)
        setClosing(null)
        toast('이슈를 닫았어요.')
        issues.reload()
    }
    return (
        <div className="stack">
            <h1>결제 이슈</h1>
            <p className="muted">PortOne 취소가 실패했거나 결과를 확인하지 못한 결제예요. 환불 결과 미확인 이슈가 열려 있는 동안에는 그 주문의 배송과 새 클레임이 막혀요.</p>
            <Tabs options={[['OPEN', '확인 필요'], ['RESOLVED', '처리됨']]} value={query.status} onChange={(status) => setQuery({page: 0, status})}/>
            <Loaded state={issues} empty="해당하는 이슈가 없어요.">
                {(d) => (
                    <>
                        <Table
                            rows={d.content}
                            rowKey="id"
                            columns={[
                                ['발생 시각', (i) => dateTime(i.createdAt), 'date'],
                                ['종류', (i) => <>{ISSUE_TYPE[i.type] || i.type}<br/><span className="small muted">{i.reason}</span></>],
                                ['결제 ID', (i) => <>{i.portonePaymentId}{i.orderId && <><br/><span className="small muted">주문 {i.orderId}</span></>}</>],
                                ['금액', (i) => won(i.amount), 'num'],
                                ['시도', (i) => <>{i.attemptCount}번<br/><span className="small muted">{dateTime(i.lastAttemptedAt)}</span></>],
                                ['내용', (i) => i.lastError && <span className="small">{i.lastError}</span>],
                                ['', (i) => i.status === 'OPEN'
                                    ? <div className="row">
                                        {i.retryable
                                            ? <Btn kind="mini" disabled={busy} onClick={() => retry(i)}>다시 시도</Btn>
                                            : <span className="small muted">판매자가 반품 검수 완료를 다시 처리해야 해요.</span>}
                                        <Btn kind="plain mini" disabled={busy} onClick={() => setClosing(i)}>닫기</Btn>
                                    </div>
                                    : <span className="small muted">{dateTime(i.resolvedAt)}</span>],
                            ]}
                        />
                        <Pager data={d} onPage={(page) => setQuery({...query, page})}/>
                    </>
                )}
            </Loaded>
            {closing && (
                <Modal title="결제 이슈 닫기" onClose={() => setClosing(null)}>
                    <p>PortOne 콘솔에서 결제 {closing.portonePaymentId}의 취소 내역을 먼저 확인해 주세요. 닫아도 돈이 환불되거나 우리 환불 기록이 바뀌지는 않아요.</p>
                    <Form fields={CLOSE_FIELDS} submit="이슈 닫기" onSubmit={close}/>
                </Modal>
            )}
        </div>
    )
}
