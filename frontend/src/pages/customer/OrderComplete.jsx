import {Link, useSearchParams} from 'react-router-dom'
import {customerApi} from '../../api/client'
import {Btn, Empty, Status} from '../../components/ui'
import {dateTime, won} from '../../lib/format'
import {useLoad} from '../../lib/hooks'

// 자동 취소를 확인하지 못한 결제: 502지만 고객센터에 문의하라는 서버 메시지를 그대로 보여 준다
const CANCEL_CHECK_CODES = ['PAYMENT-009', 'PAYMENT-012']

// 결제창이 끝난 뒤 오는 화면 (PC는 주문서에서 이동, 모바일은 PortOne이 redirectUrl로 보냄)
// 서버에 결제 승인을 요청하고, 승인되면 주문 완료를 보여 준다.
// 같은 결제로 다시 요청해도 서버는 같은 결과를 돌려주므로, 새로고침해도 안전하다
export default function OrderComplete() {
    const [params] = useSearchParams()
    const orderId = Number(params.get('orderId'))
    const paymentId = params.get('paymentId')
    // 모바일에서 결제를 취소하거나 실패하면 PortOne이 code와 message를 붙여 보낸다
    const failed = params.get('code') ? params.get('message') || '결제를 완료하지 못했어요.' : null

    const confirm = useLoad(
        () => (failed || !paymentId ? null : customerApi.post('/customer/payments/confirm', {
            orderId,
            portonePaymentId: paymentId
        })),
        [orderId, paymentId, failed],
    )

    const orderLink = <Link className="btn" to={`/my/orders/${orderId}`}>주문 상세 보기</Link>

    if (failed || !paymentId) {
        return (
            <Empty
                action={<div className="row">{orderLink}<Link className="btn plain" to="/cart">장바구니로 가기</Link></div>}>
                {failed || '결제 정보가 없어요.'} 결제하지 않은 주문은 30분 뒤에 자동으로 취소돼요.
            </Empty>
        )
    }
    if (confirm.loading) return <p className="muted" role="status">결제를 확인하고 있어요. 이 화면을 닫지 말아 주세요.</p>
    if (confirm.error) {
        const {status, code} = confirm.error
        const temporary = (!status || status >= 500) && !CANCEL_CHECK_CODES.includes(code)
        return (
            <Empty
                action={<div className="row">{orderLink}<Btn kind="plain" onClick={confirm.reload}>다시 확인하기</Btn></div>}>
                {temporary
                    ? '결제 확인이 늦어지고 있어요. 결제가 완료됐다면 잠시 후 주문 상세에서 확인할 수 있어요.'
                    : confirm.error.message}
            </Empty>
        )
    }

    const paid = confirm.data
    return (
        <div className="stack-l" style={{maxWidth: 640, margin: '48px auto', textAlign: 'center'}}>
            <section className="panel stack" style={{padding: '48px 32px', gap: 'var(--s3)'}}>
                <h1 style={{fontSize: '1.75rem'}}>주문이 완료되었습니다</h1>
                <p>주문번호 {paid.orderNumber}</p>
                <p>최종 결제 금액 <strong>{won(paid.amount)}</strong></p>
                <p><Status value={paid.status}/> {dateTime(paid.paidAt)}</p>
            </section>
            <div className="row" style={{justifyContent: 'center', gap: 'var(--s4)'}}>
                <Link className="btn" style={{minWidth: 200}} to={`/my/orders/${orderId}`}>주문 상세 보기</Link>
                <Link className="btn plain" style={{minWidth: 200}} to="/">쇼핑 계속하기</Link>
            </div>
        </div>
    )
}
