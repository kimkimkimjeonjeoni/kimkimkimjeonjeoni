import {useState} from 'react'
import {adminApi} from '../../api/client'
import {Loaded, Pager, Status, Table, Tabs} from '../../components/ui'
import {dateTime} from '../../lib/format'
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
